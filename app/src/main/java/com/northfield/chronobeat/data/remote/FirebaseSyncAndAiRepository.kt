package com.northfield.chronobeat.data.remote

import android.content.Context
import android.graphics.Bitmap
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.northfield.chronobeat.BuildConfig
import com.northfield.chronobeat.domain.model.AiCaliberDiagnosis
import com.northfield.chronobeat.domain.model.CaliberCatalog
import com.northfield.chronobeat.domain.model.TimingSessionRecord
import com.northfield.chronobeat.domain.model.WatchRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Locale

@Serializable
private data class GeminiCaliberJson(
    val caliberGuess: String = "",
    val probableBph: Int = 28800,
    val recommendedLiftAngleDeg: Double = 52.0,
    val coscToleranceText: String = "-4/+6 s/d",
    val regulationAdvice: String = "",
    val confidenceLabel: String = "Medium",
)

data class MeasuredTelemetry(
    val rateSecPerDay: Double,
    val beatErrorMs: Double,
    val amplitudeDeg: Double,
    val bph: Int,
)

data class CloudAuthUiState(
    val isSignedIn: Boolean = false,
    val userDisplayName: String? = null,
    val userEmail: String? = null,
    val userUid: String? = null,
    val isFirebaseConfigured: Boolean = false,
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
)

/**
 * Integrates Firebase AI Logic (gemini-2.5-flash) multimodal caliber lookup and
 * optional tenant-scoped Firebase Auth + Named Cloud Firestore sync.
 * Degrades deterministically when google-services.json is absent in PR CI or offline.
 */
class FirebaseSyncAndAiRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun isFirebaseInitialized(): Boolean =
        runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    fun currentAuthState(): CloudAuthUiState {
        if (!isFirebaseInitialized()) {
            return CloudAuthUiState(
                isFirebaseConfigured = false,
                statusMessage = "Local offline mode (Firebase config not bundled in this build).",
            )
        }
        val auth = tenantAuth()
        val user = auth?.currentUser
        return CloudAuthUiState(
            isSignedIn = user != null,
            userDisplayName = user?.displayName,
            userEmail = user?.email,
            userUid = user?.uid,
            isFirebaseConfigured = true,
        )
    }

    private fun tenantAuth(): FirebaseAuth? = runCatching {
        FirebaseAuth.getInstance().apply {
            setTenantId(BuildConfig.FIREBASE_TENANT_ID)
        }
    }.getOrNull()

    private fun namedFirestore(): FirebaseFirestore? = runCatching {
        FirebaseFirestore.getInstance(
            FirebaseApp.getInstance(),
            BuildConfig.FIRESTORE_DATABASE_ID,
        )
    }.getOrNull()

    suspend fun signInWithGoogle(activityContext: Context): Result<CloudAuthUiState> =
        withContext(Dispatchers.IO) {
            runCatching {
                val auth = tenantAuth()
                    ?: error("Firebase Auth is not initialized in this build.")
                val webClientResId = context.resources.getIdentifier(
                    "default_web_client_id",
                    "string",
                    context.packageName,
                )
                val serverClientId = if (webClientResId != 0) context.getString(webClientResId) else ""
                require(serverClientId.isNotBlank()) {
                    "Google Web OAuth Client ID is not configured yet for Credential Manager."
                }

                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(serverClientId)
                    .build()
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
                val result = try {
                    CredentialManager.create(activityContext).getCredential(activityContext, request)
                } catch (_: NoCredentialException) {
                    error("No Google account credentials available on this device.")
                } catch (credErr: GetCredentialException) {
                    error(credErr.errorMessage?.toString() ?: "Google Sign-In failed.")
                }
                val tokenCred = GoogleIdTokenCredential.createFrom(result.credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(tokenCred.idToken, null)
                auth.signInWithCredential(firebaseCred).await()
                currentAuthState().copy(statusMessage = "Signed in to ChronoBeat Cloud Bench.")
            }
        }

    fun signOut(): CloudAuthUiState {
        tenantAuth()?.signOut()
        return currentAuthState().copy(statusMessage = "Signed out. Local bench vault remains intact.")
    }

    suspend fun syncVaultToCloud(
        watches: List<WatchRecord>,
        sessions: List<TimingSessionRecord>,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val auth = tenantAuth() ?: error("Firebase not configured.")
            val uid = auth.currentUser?.uid ?: error("Sign in first to sync your bench vault.")
            val db = namedFirestore() ?: error("Named Firestore database unavailable.")

            val base = db.collection("users").document(uid)
            val batch = db.batch()
            watches.take(100).forEach { watch ->
                val ref = base.collection("records").document("watches")
                    .collection("items").document(watch.id)
                batch.set(
                    ref,
                    mapOf(
                        "id" to watch.id,
                        "name" to watch.name,
                        "brand" to watch.brand,
                        "referenceNumber" to watch.referenceNumber,
                        "caliberName" to watch.caliberName,
                        "bph" to watch.bph,
                        "liftAngleDeg" to watch.liftAngleDeg,
                        "lastServiceDateText" to watch.lastServiceDateText,
                        "updatedAtMs" to watch.updatedAtMs,
                    ),
                )
            }
            sessions.take(100).forEach { session ->
                val ref = base.collection("records").document("timing_sessions")
                    .collection("items").document(session.id)
                batch.set(
                    ref,
                    mapOf(
                        "id" to session.id,
                        "watchId" to session.watchId,
                        "watchName" to session.watchName,
                        "caliberName" to session.caliberName,
                        "bph" to session.bph,
                        "liftAngleDeg" to session.liftAngleDeg,
                        "meanRateSecPerDay" to session.meanRateSecPerDay,
                        "positionalDeltaSecPerDay" to session.positionalDeltaSecPerDay,
                        "maxBeatErrorMs" to session.maxBeatErrorMs,
                        "meanAmplitudeDeg" to session.meanAmplitudeDeg,
                        "coscPassed" to session.coscPassed,
                        "createdAtMs" to session.createdAtMs,
                    ),
                )
            }
            batch.set(
                base.collection("backups").document("latest"),
                mapOf(
                    "watchCount" to watches.size,
                    "sessionCount" to sessions.size,
                    "syncedAtMs" to System.currentTimeMillis(),
                ),
            )
            batch.commit().await()
            watches.size + sessions.size
        }
    }

    /**
     * Analyzes watch dial/caseback photo + measured timegrapher telemetry using
     * Firebase AI Logic (`gemini-2.5-flash`), falling back cleanly to deterministic
     * horological reference analysis when offline or unprovisioned.
     */
    suspend fun analyzeCaliberAndTriage(
        queryText: String,
        photoBitmap: Bitmap?,
        telemetry: MeasuredTelemetry,
    ): AiCaliberDiagnosis = withContext(Dispatchers.IO) {
        if (isFirebaseInitialized()) {
            val liveResult = runCatching {
                val model = Firebase.ai(backend = GenerativeBackend.googleAI())
                    .generativeModel(modelName = "gemini-2.5-flash")
                val prompt = buildGeminiPrompt(queryText, telemetry)
                val response = model.generateContent(
                    content {
                        if (photoBitmap != null) image(photoBitmap)
                        text(prompt)
                    },
                )
                val parsed = json.decodeFromString<GeminiCaliberJson>(extractJsonObject(response.text.orEmpty()))
                AiCaliberDiagnosis(
                    caliberGuess = parsed.caliberGuess.ifBlank { "Mechanical Caliber (${telemetry.bph} BPH)" },
                    probableBph = parsed.probableBph.takeIf { it in 14400..36000 } ?: telemetry.bph,
                    recommendedLiftAngleDeg = parsed.recommendedLiftAngleDeg.coerceIn(30.0, 68.0),
                    coscToleranceText = parsed.coscToleranceText.ifBlank { "-4 to +6 s/day (COSC)" },
                    regulationAdvice = parsed.regulationAdvice.ifBlank {
                        buildDeterministicAdvice(telemetry)
                    },
                    confidenceLabel = parsed.confidenceLabel.ifBlank { "High" },
                    isLiveGemini = true,
                    analyzedAtMs = System.currentTimeMillis(),
                )
            }.getOrNull()

            if (liveResult != null) return@withContext liveResult
        }

        offlineReferenceFallback(queryText, telemetry)
    }

    private fun buildGeminiPrompt(queryText: String, telemetry: MeasuredTelemetry): String {
        val rateStr = "%.1f".format(Locale.US, telemetry.rateSecPerDay)
        val beatStr = "%.1f".format(Locale.US, telemetry.beatErrorMs)
        val ampStr = telemetry.amplitudeDeg.toInt()
        return buildString {
            appendLine("You are a master Swiss watchmaker and horological timegrapher analyst.")
            appendLine("Identify the watch caliber and provide regulation vs. service triage.")
            appendLine("Reference: ${queryText.ifBlank { "Mechanical watch photo attached" }}")
            appendLine("Telemetry: ${telemetry.bph} BPH, rate=$rateStr s/d, beatError=$beatStr ms, amp=$ampStr deg.")
            appendLine(
                "Reply ONLY with JSON: {\"caliberGuess\":\"...\",\"probableBph\":28800," +
                    "\"recommendedLiftAngleDeg\":52.0,\"coscToleranceText\":\"...\"," +
                    "\"regulationAdvice\":\"...\",\"confidenceLabel\":\"High|Medium|Low\"}",
            )
        }
    }

    private fun extractJsonObject(raw: String): String {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        return if (start >= 0 && end > start) raw.substring(start, end + 1) else "{}"
    }

    private fun offlineReferenceFallback(
        queryText: String,
        telemetry: MeasuredTelemetry,
    ): AiCaliberDiagnosis {
        val lowered = queryText.lowercase()
        val matched = CaliberCatalog.presets.firstOrNull { preset ->
            lowered.contains(preset.id.replace("_", " ")) ||
                lowered.contains(preset.name.lowercase().substringBefore(" ")) ||
                lowered.contains(preset.manufacturer.lowercase().substringBefore(" "))
        } ?: CaliberCatalog.presets.firstOrNull { it.bph == telemetry.bph } ?: CaliberCatalog.presets.first()

        return AiCaliberDiagnosis(
            caliberGuess = "${matched.manufacturer} ${matched.name}",
            probableBph = matched.bph,
            recommendedLiftAngleDeg = matched.liftAngleDeg,
            coscToleranceText = "${matched.minExpectedRateSecPerDay.toInt()} to " +
                "+${matched.maxExpectedRateSecPerDay.toInt()} s/day",
            regulationAdvice = buildDeterministicAdvice(telemetry),
            confidenceLabel = if (queryText.isBlank()) "Offline BPH Match" else "Offline Reference Match",
            isLiveGemini = false,
            analyzedAtMs = System.currentTimeMillis(),
        )
    }

    private fun buildDeterministicAdvice(telemetry: MeasuredTelemetry): String = buildString {
        val rate = telemetry.rateSecPerDay
        val rateFmt = "%.1f".format(Locale.US, rate)
        val beatFmt = "%.1f".format(Locale.US, telemetry.beatErrorMs)
        when {
            rate > 35.0 ->
                append("High positive rate (+$rateFmt s/d): check hairspring magnetization before regulating. ")
            rate < -25.0 ->
                append("Significant loss ($rateFmt s/d): inspect mainspring torque and service history. ")
            rate in -4.0..6.0 ->
                append("Rate within COSC chronometer window (-4/+6 s/d). ")
            else ->
                append("Moderate offset ($rateFmt s/d): minor regulator index adjustment recommended. ")
        }
        if (telemetry.beatErrorMs > 0.8) {
            append("Beat error ($beatFmt ms) exceeds 0.8 ms — adjust movable stud carrier. ")
        } else {
            append("Beat error healthy ($beatFmt ms). ")
        }
        if (telemetry.amplitudeDeg in 120.0..220.0) {
            append("Low amplitude (${telemetry.amplitudeDeg.toInt()}°): verify lift angle or service escapement.")
        } else {
            append("Balance amplitude strong (${telemetry.amplitudeDeg.toInt()}°).")
        }
    }
}
