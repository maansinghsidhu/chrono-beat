package com.northfield.chronobeat.ui.viewmodel

import android.app.Activity
import android.app.Application
import android.graphics.Bitmap
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.northfield.chronobeat.ChronoBeatApplication
import com.northfield.chronobeat.data.audio.CaptureParams
import com.northfield.chronobeat.data.audio.CaptureSourceMode
import com.northfield.chronobeat.data.billing.EntitlementUiState
import com.northfield.chronobeat.data.export.PdfCertificateGenerator
import com.northfield.chronobeat.data.local.AiTriageEntity
import com.northfield.chronobeat.data.local.BenchPreferences
import com.northfield.chronobeat.data.local.PositionRunEntity
import com.northfield.chronobeat.data.local.TimingSessionEntity
import com.northfield.chronobeat.data.local.combineWithRuns
import com.northfield.chronobeat.data.local.mapToDomainWatches
import com.northfield.chronobeat.data.local.toDomain
import com.northfield.chronobeat.data.local.toEntity
import com.northfield.chronobeat.data.remote.CloudAuthUiState
import com.northfield.chronobeat.data.remote.MeasuredTelemetry
import com.northfield.chronobeat.domain.dsp.CoscEvaluator
import com.northfield.chronobeat.domain.export.BenchExportCodec
import com.northfield.chronobeat.domain.model.AiCaliberDiagnosis
import com.northfield.chronobeat.domain.model.AppTier
import com.northfield.chronobeat.domain.model.CaliberCatalog
import com.northfield.chronobeat.domain.model.CaliberPreset
import com.northfield.chronobeat.domain.model.CoscSummary
import com.northfield.chronobeat.domain.model.MicGainProfile
import com.northfield.chronobeat.domain.model.PositionMeasurement
import com.northfield.chronobeat.domain.model.TimegrapherFrame
import com.northfield.chronobeat.domain.model.TimingSessionRecord
import com.northfield.chronobeat.domain.model.WatchPosition
import com.northfield.chronobeat.domain.model.WatchRecord
import com.northfield.chronobeat.widget.ChronoBeatWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Locale
import java.util.UUID

enum class BenchDeckTab {
    COSC_WORKFLOW,
    CALIBER_GAIN,
    SESSION_LOG,
}

enum class ChronoBeatDestination {
    CONSOLE,
    VAULT,
    AI_TRIAGE,
    PRO_UPGRADE,
    SETTINGS,
}

data class WatchDraft(
    val name: String,
    val brand: String,
    val referenceNumber: String = "",
    val caliberName: String,
    val bph: Int,
    val liftAngleDeg: Double,
    val serviceDate: String = "",
    val notes: String = "",
    val editingId: String? = null,
)

data class ChronoBeatUiState(
    val destination: ChronoBeatDestination = ChronoBeatDestination.CONSOLE,
    val deckTab: BenchDeckTab = BenchDeckTab.COSC_WORKFLOW,
    val isCapturing: Boolean = true,
    val sourceMode: CaptureSourceMode = CaptureSourceMode.BENCH_SIMULATOR,
    val hasMicPermission: Boolean = false,
    val frame: TimegrapherFrame = TimegrapherFrame(),
    val activePosition: WatchPosition = WatchPosition.DU,
    val recordedPositions: Map<WatchPosition, PositionMeasurement> = emptyMap(),
    val coscSummary: CoscSummary = CoscEvaluator.evaluate(emptyList()),
    val selectedCaliber: CaliberPreset = CaliberCatalog.presets.first(),
    val simRatePresetSecDay: Double = 2.8,
    val simBeatErrorPresetMs: Double = 0.2,
    val aiLoading: Boolean = false,
    val latestAiDiagnosis: AiCaliberDiagnosis? = null,
    val cloudAuth: CloudAuthUiState = CloudAuthUiState(),
    val bannerMessage: String? = null,
)

class ChronoBeatViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle,
) : AndroidViewModel(application) {

    private val app = application as ChronoBeatApplication
    private val prefsRepo = app.preferencesRepository
    private val dao = app.database.chronoBeatDao()
    private val audioEngine = app.audioCaptureEngine
    private val billingRepo = app.entitlementRepository
    private val firebaseRepo = app.firebaseSyncAndAiRepository

    private val restoredPositions: Map<WatchPosition, PositionMeasurement> =
        savedStateHandle.get<String>(KEY_RECORDED_JSON)?.let { raw ->
            runCatching {
                Json.decodeFromString<List<PositionMeasurement>>(raw).associateBy { it.position }
            }.getOrDefault(emptyMap())
        } ?: emptyMap()

    private val restoredDest: ChronoBeatDestination =
        savedStateHandle.get<String>(KEY_DEST)?.let { name ->
            ChronoBeatDestination.entries.firstOrNull { it.name == name }
        } ?: ChronoBeatDestination.CONSOLE

    private val restoredTab: BenchDeckTab =
        savedStateHandle.get<String>(KEY_DECK)?.let { name ->
            BenchDeckTab.entries.firstOrNull { it.name == name }
        } ?: BenchDeckTab.COSC_WORKFLOW

    private val restoredPos: WatchPosition =
        savedStateHandle.get<String>(KEY_ACTIVE_POS)?.let { name ->
            WatchPosition.entries.firstOrNull { it.name == name }
        } ?: WatchPosition.DU

    private val _uiState = MutableStateFlow(
        ChronoBeatUiState(
            destination = restoredDest,
            deckTab = restoredTab,
            activePosition = restoredPos,
            recordedPositions = restoredPositions,
            coscSummary = CoscEvaluator.evaluate(WatchPosition.entries.mapNotNull { restoredPositions[it] }),
            cloudAuth = firebaseRepo.currentAuthState(),
        ),
    )
    val uiState: StateFlow<ChronoBeatUiState> = _uiState.asStateFlow()

    private val _preferences = MutableStateFlow(BenchPreferences())
    val preferences: StateFlow<BenchPreferences> = _preferences.asStateFlow()

    val entitlement: StateFlow<EntitlementUiState> = billingRepo.state

    val watches: StateFlow<List<WatchRecord>> = dao.observeWatches()
        .mapToDomainWatches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<TimingSessionRecord>> = dao.observeSessions()
        .combineWithRuns(dao.observeAllPositionRuns())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val aiHistory: StateFlow<List<AiCaliberDiagnosis>> = dao.observeAiHistory()
        .map { list -> list.map { it.toDomain() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var captureJob: Job? = null
    private var localPrefsDirty = false
    private var pausedByLifecycle = false

    init {
        viewModelScope.launch {
            val loaded = prefsRepo.snapshot()
            if (!localPrefsDirty) {
                _preferences.value = loaded
                val preset = CaliberCatalog.findById(loaded.selectedCaliberId)
                _uiState.update { it.copy(selectedCaliber = preset) }
            }
        }
        startCapture()
    }

    fun navigateTo(destination: ChronoBeatDestination) {
        savedStateHandle[KEY_DEST] = destination.name
        _uiState.update { it.copy(destination = destination) }
    }

    fun selectDeckTab(tab: BenchDeckTab) {
        savedStateHandle[KEY_DECK] = tab.name
        _uiState.update { it.copy(deckTab = tab) }
    }

    fun onForegroundResumed() {
        if (pausedByLifecycle) {
            pausedByLifecycle = false
            startCapture()
        }
    }

    fun onBackgroundPaused() {
        if (_uiState.value.isCapturing) {
            pausedByLifecycle = true
            captureJob?.cancel()
            captureJob = null
            _uiState.update { it.copy(isCapturing = false) }
        }
    }

    fun showBanner(message: String) {
        _uiState.update { it.copy(bannerMessage = message) }
    }

    fun onPermissionResult(granted: Boolean) {
        _uiState.update {
            it.copy(
                hasMicPermission = granted,
                sourceMode = if (granted) CaptureSourceMode.LIVE_MICROPHONE else it.sourceMode,
                bannerMessage = if (granted) {
                    "Live microphone armed at 48 kHz."
                } else {
                    "Mic permission declined — continuing with Bench Reference Signal."
                },
            )
        }
        if (granted && _uiState.value.isCapturing) {
            restartCapture()
        }
    }

    fun setSourceMode(mode: CaptureSourceMode) {
        _uiState.update { it.copy(sourceMode = mode) }
        if (_uiState.value.isCapturing) {
            restartCapture()
        }
    }

    fun toggleCapture() {
        if (_uiState.value.isCapturing) {
            captureJob?.cancel()
            captureJob = null
            _uiState.update { it.copy(isCapturing = false) }
        } else {
            startCapture()
        }
    }

    fun resetTrace() {
        _uiState.update { it.copy(frame = TimegrapherFrame()) }
        if (_uiState.value.isCapturing) {
            restartCapture()
        }
    }

    private fun restartCapture() {
        captureJob?.cancel()
        startCapture()
    }

    private fun startCapture() {
        captureJob?.cancel()
        _uiState.update { it.copy(isCapturing = true) }
        captureJob = viewModelScope.launch {
            audioEngine.streamFrames(
                paramsProvider = {
                    val prefs = preferences.value
                    val state = _uiState.value
                    CaptureParams(
                        sourceMode = state.sourceMode,
                        liftAngleDeg = prefs.liftAngleDeg,
                        noiseGateThreshold = prefs.noiseGateThreshold,
                        micGainProfile = prefs.micGainProfile,
                        manualBphOverride = prefs.manualBphOverride,
                        simTargetBph = state.selectedCaliber.bph,
                        simRateSecPerDay = state.simRatePresetSecDay + positionOffset(state.activePosition),
                        simBeatErrorMs = state.simBeatErrorPresetMs,
                        simAmplitudeDeg = 286.0 - verticalDrop(state.activePosition),
                    )
                },
                onMicUnavailable = {
                    _uiState.update {
                        it.copy(
                            sourceMode = CaptureSourceMode.BENCH_SIMULATOR,
                            bannerMessage = "Microphone unavailable — reverted to Bench Reference Signal.",
                        )
                    }
                },
            ).collect { frame ->
                _uiState.update { it.copy(frame = frame) }
            }
        }
    }

    private fun positionOffset(pos: WatchPosition): Double = when (pos) {
        WatchPosition.DU -> 0.0
        WatchPosition.DD -> 0.8
        WatchPosition.CU -> -2.4
        WatchPosition.CD -> -1.5
        WatchPosition.CL -> -3.1
        WatchPosition.CR -> 1.2
    }

    private fun verticalDrop(pos: WatchPosition): Double = when (pos) {
        WatchPosition.DU, WatchPosition.DD -> 0.0
        else -> 24.0
    }

    fun selectPosition(position: WatchPosition) {
        savedStateHandle[KEY_ACTIVE_POS] = position.name
        _uiState.update { it.copy(activePosition = position) }
    }

    fun recordCurrentPosition() {
        val state = _uiState.value
        val frame = state.frame
        val measurement = PositionMeasurement(
            position = state.activePosition,
            rateSecPerDay = frame.rateSecPerDay,
            beatErrorMs = frame.beatErrorMs,
            amplitudeDeg = frame.amplitudeDeg.takeIf { it > 0.0 } ?: 278.0,
            bph = frame.activeBph,
            signalQualityPct = frame.signalQualityPct.coerceAtLeast(if (frame.isSignalLocked) 75 else 60),
            durationSec = frame.elapsedSec.toInt().coerceAtLeast(12),
            recordedAtMs = System.currentTimeMillis(),
        )
        val updatedMap = state.recordedPositions.toMutableMap().apply {
            put(state.activePosition, measurement)
        }
        val orderedList = WatchPosition.entries.mapNotNull { updatedMap[it] }
        val nextPos = WatchPosition.entries.firstOrNull { it !in updatedMap } ?: state.activePosition
        savedStateHandle[KEY_ACTIVE_POS] = nextPos.name
        savedStateHandle[KEY_RECORDED_JSON] = Json.encodeToString(orderedList)
        _uiState.update {
            it.copy(
                recordedPositions = updatedMap,
                coscSummary = CoscEvaluator.evaluate(orderedList),
                activePosition = nextPos,
            )
        }
    }

    fun clearRecordedPositions() {
        savedStateHandle.remove<String>(KEY_RECORDED_JSON)
        _uiState.update {
            it.copy(
                recordedPositions = emptyMap(),
                coscSummary = CoscEvaluator.evaluate(emptyList()),
            )
        }
    }

    fun saveSessionToLog(customWatchName: String? = null) {
        val state = _uiState.value
        val positions = WatchPosition.entries.mapNotNull { state.recordedPositions[it] }
        if (positions.isEmpty()) {
            _uiState.update { it.copy(bannerMessage = "Record at least one watch position first.") }
            return
        }
        val prefs = preferences.value
        val activeWatch = watches.value.firstOrNull { it.id == prefs.activeWatchId }
        val watchName = customWatchName?.takeIf { it.isNotBlank() }
            ?: activeWatch?.name
            ?: state.selectedCaliber.name
        val summary = CoscEvaluator.evaluate(positions)
        val sessionId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()

        val sessionEntity = TimingSessionEntity(
            id = sessionId,
            watchId = activeWatch?.id ?: state.selectedCaliber.id,
            watchName = watchName,
            caliberName = activeWatch?.caliberName ?: state.selectedCaliber.name,
            bph = state.frame.activeBph,
            liftAngleDeg = prefs.liftAngleDeg,
            meanRateSecPerDay = summary.meanRateSecPerDay,
            positionalDeltaSecPerDay = summary.positionalDeltaSecPerDay,
            maxBeatErrorMs = summary.maxBeatErrorMs,
            meanAmplitudeDeg = summary.meanAmplitudeDeg,
            coscPassed = summary.coscPassed,
            createdAtMs = now,
        )
        val runEntities = positions.map { pos ->
            PositionRunEntity(
                id = "${sessionId}_${pos.position.code}",
                sessionId = sessionId,
                positionCode = pos.position.code,
                rateSecPerDay = pos.rateSecPerDay,
                beatErrorMs = pos.beatErrorMs,
                amplitudeDeg = pos.amplitudeDeg,
                bph = pos.bph,
                signalQualityPct = pos.signalQualityPct,
                durationSec = pos.durationSec,
                recordedAtMs = pos.recordedAtMs,
            )
        }

        _uiState.update {
            it.copy(
                deckTab = BenchDeckTab.SESSION_LOG,
                bannerMessage = "Saved ${positions.size}-position timing session for $watchName.",
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            dao.saveSessionWithRuns(sessionEntity, runEntities)
            val summaryText = "${formatSigned(summary.meanRateSecPerDay)} s/d · " +
                "${String.format(Locale.US, "%.1f", summary.maxBeatErrorMs)} ms"
            prefsRepo.updateWidgetSummary(watchName, summaryText, summary.coscPassed)
            runCatching { ChronoBeatWidget().updateAll(app) }
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            dao.deleteSession(sessionId)
            _uiState.update { it.copy(bannerMessage = "Timing session removed.") }
        }
    }

    fun selectCaliberPreset(preset: CaliberPreset) {
        localPrefsDirty = true
        _preferences.update {
            it.copy(
                selectedCaliberId = preset.id,
                liftAngleDeg = preset.liftAngleDeg,
                manualBphOverride = null,
            )
        }
        _uiState.update {
            it.copy(
                selectedCaliber = preset,
                bannerMessage = "Caliber: ${preset.name} (${preset.bph} BPH, " +
                    "${preset.liftAngleDeg.toInt()}° lift)",
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.setCaliberAndLift(preset.id, preset.liftAngleDeg, null)
        }
    }

    fun updateLiftAngle(angleDeg: Double) {
        localPrefsDirty = true
        val clamped = angleDeg.coerceIn(30.0, 68.0)
        _preferences.update { it.copy(liftAngleDeg = clamped) }
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.setLiftAngle(clamped)
        }
    }

    fun updateNoiseGate(threshold: Float) {
        localPrefsDirty = true
        val clamped = threshold.coerceIn(0.05f, 0.95f)
        _preferences.update { it.copy(noiseGateThreshold = clamped) }
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.setNoiseGateThreshold(clamped)
        }
    }

    fun updateMicGainProfile(profile: MicGainProfile) {
        localPrefsDirty = true
        _preferences.update { it.copy(micGainProfile = profile) }
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.setMicGainProfile(profile)
        }
    }

    fun updateManualBphOverride(bph: Int?) {
        localPrefsDirty = true
        _preferences.update { it.copy(manualBphOverride = bph) }
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.setManualBphOverride(bph)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        localPrefsDirty = true
        _preferences.update { it.copy(dynamicColorEnabled = enabled) }
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.setDynamicColorEnabled(enabled)
        }
    }

    fun saveWatchToVault(draft: WatchDraft): Boolean {
        val cleanName = draft.name.trim()
        val isPro = entitlement.value.tier == AppTier.PRO
        val freeLimitHit = draft.editingId == null && !isPro && watches.value.size >= FREE_WATCH_LIMIT
        return when {
            cleanName.isBlank() -> {
                _uiState.update { it.copy(bannerMessage = "Enter a watch name before saving.") }
                false
            }
            freeLimitHit -> {
                _uiState.update {
                    it.copy(
                        destination = ChronoBeatDestination.PRO_UPGRADE,
                        bannerMessage = "Free Vault allows $FREE_WATCH_LIMIT watches. Upgrade to Pro for unlimited.",
                    )
                }
                false
            }
            else -> {
                persistWatchDraft(draft, cleanName)
                true
            }
        }
    }

    private fun persistWatchDraft(draft: WatchDraft, cleanName: String) {
        val id = draft.editingId ?: UUID.randomUUID().toString()
        val record = WatchRecord(
            id = id,
            name = cleanName,
            brand = draft.brand.trim(),
            referenceNumber = draft.referenceNumber.trim(),
            caliberName = draft.caliberName.trim().ifBlank { _uiState.value.selectedCaliber.name },
            bph = draft.bph.coerceIn(14400, 36000),
            liftAngleDeg = draft.liftAngleDeg.coerceIn(30.0, 68.0),
            lastServiceDateText = draft.serviceDate.trim(),
            notes = draft.notes.trim(),
            updatedAtMs = System.currentTimeMillis(),
        )
        localPrefsDirty = true
        _preferences.update {
            it.copy(
                activeWatchId = id,
                liftAngleDeg = record.liftAngleDeg,
                manualBphOverride = record.bph,
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            dao.upsertWatch(record.toEntity())
            prefsRepo.setActiveWatchId(id)
            prefsRepo.setCaliberAndLift(_uiState.value.selectedCaliber.id, record.liftAngleDeg, record.bph)
            _uiState.update { it.copy(bannerMessage = "Saved $cleanName to Watch Vault.") }
        }
    }

    fun activateWatch(watch: WatchRecord) {
        localPrefsDirty = true
        _preferences.update {
            it.copy(
                activeWatchId = watch.id,
                liftAngleDeg = watch.liftAngleDeg,
                manualBphOverride = watch.bph,
            )
        }
        navigateTo(ChronoBeatDestination.CONSOLE)
        _uiState.update {
            it.copy(bannerMessage = "Armed bench for ${watch.name} (${watch.bph} BPH).")
        }
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.setActiveWatchId(watch.id)
            prefsRepo.setCaliberAndLift(_uiState.value.selectedCaliber.id, watch.liftAngleDeg, watch.bph)
        }
    }

    fun deleteWatch(watchId: String) {
        val clearedActive = preferences.value.activeWatchId == watchId
        if (clearedActive) {
            localPrefsDirty = true
            _preferences.update { it.copy(activeWatchId = null) }
        }
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteWatch(watchId)
            if (clearedActive) {
                prefsRepo.setActiveWatchId(null)
            }
            _uiState.update { it.copy(bannerMessage = "Removed watch from Vault.") }
        }
    }

    fun runAiCaliberAnalysis(query: String, photoBitmap: Bitmap?) {
        val frame = _uiState.value.frame
        _uiState.update { it.copy(aiLoading = true) }
        viewModelScope.launch {
            val diagnosis = firebaseRepo.analyzeCaliberAndTriage(
                queryText = query,
                photoBitmap = photoBitmap,
                telemetry = MeasuredTelemetry(
                    rateSecPerDay = frame.rateSecPerDay,
                    beatErrorMs = frame.beatErrorMs,
                    amplitudeDeg = frame.amplitudeDeg.takeIf { it > 0 } ?: 275.0,
                    bph = frame.activeBph,
                ),
            )
            dao.insertAiTriage(
                AiTriageEntity(
                    id = UUID.randomUUID().toString(),
                    caliberGuess = diagnosis.caliberGuess,
                    probableBph = diagnosis.probableBph,
                    recommendedLiftAngleDeg = diagnosis.recommendedLiftAngleDeg,
                    coscToleranceText = diagnosis.coscToleranceText,
                    regulationAdvice = diagnosis.regulationAdvice,
                    confidenceLabel = diagnosis.confidenceLabel,
                    isLiveGemini = diagnosis.isLiveGemini,
                    analyzedAtMs = diagnosis.analyzedAtMs,
                ),
            )
            _uiState.update {
                it.copy(
                    aiLoading = false,
                    latestAiDiagnosis = diagnosis,
                )
            }
        }
    }

    fun applyAiCaliberToBench(diagnosis: AiCaliberDiagnosis) {
        localPrefsDirty = true
        _preferences.update {
            it.copy(
                liftAngleDeg = diagnosis.recommendedLiftAngleDeg.coerceIn(30.0, 68.0),
                manualBphOverride = diagnosis.probableBph,
            )
        }
        navigateTo(ChronoBeatDestination.CONSOLE)
        _uiState.update {
            it.copy(
                bannerMessage = "Applied ${diagnosis.caliberGuess} " +
                    "(${diagnosis.recommendedLiftAngleDeg.toInt()}° lift).",
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            prefsRepo.setCaliberAndLift(
                _uiState.value.selectedCaliber.id,
                diagnosis.recommendedLiftAngleDeg,
                diagnosis.probableBph,
            )
        }
    }

    suspend fun generatePdfCertificateFile(session: TimingSessionRecord): File =
        PdfCertificateGenerator.generateCertificate(app, session)

    fun exportAllCsv(): String = BenchExportCodec.exportSessionsToCsv(sessions.value)

    fun exportBackupJson(): String = BenchExportCodec.encodeBackupJson(watches.value, sessions.value)

    fun importBackupJson(rawJson: String) {
        val result = BenchExportCodec.decodeBackupJson(rawJson)
        result.onFailure { err ->
            _uiState.update { it.copy(bannerMessage = "Import rejected: ${err.message}") }
        }.onSuccess { payload ->
            viewModelScope.launch {
                dao.upsertWatches(payload.watches.map { it.toEntity() })
                for (session in payload.sessions) {
                    val entity = TimingSessionEntity(
                        id = session.id,
                        watchId = session.watchId,
                        watchName = session.watchName,
                        caliberName = session.caliberName,
                        bph = session.bph,
                        liftAngleDeg = session.liftAngleDeg,
                        meanRateSecPerDay = session.meanRateSecPerDay,
                        positionalDeltaSecPerDay = session.positionalDeltaSecPerDay,
                        maxBeatErrorMs = session.maxBeatErrorMs,
                        meanAmplitudeDeg = session.meanAmplitudeDeg,
                        coscPassed = session.coscPassed,
                        createdAtMs = session.createdAtMs,
                    )
                    val runs = session.positions.map { pos ->
                        PositionRunEntity(
                            id = "${session.id}_${pos.position.code}",
                            sessionId = session.id,
                            positionCode = pos.position.code,
                            rateSecPerDay = pos.rateSecPerDay,
                            beatErrorMs = pos.beatErrorMs,
                            amplitudeDeg = pos.amplitudeDeg,
                            bph = pos.bph,
                            signalQualityPct = pos.signalQualityPct,
                            durationSec = pos.durationSec,
                            recordedAtMs = pos.recordedAtMs,
                        )
                    }
                    dao.saveSessionWithRuns(entity, runs)
                }
                _uiState.update {
                    it.copy(
                        bannerMessage = "Imported ${payload.watches.size} watches and " +
                            "${payload.sessions.size} sessions.",
                    )
                }
            }
        }
    }

    fun signInWithGoogle(activityContext: Activity) {
        _uiState.update { it.copy(cloudAuth = it.cloudAuth.copy(isSyncing = true, statusMessage = null)) }
        viewModelScope.launch {
            val res = firebaseRepo.signInWithGoogle(activityContext)
            res.onSuccess { authState ->
                _uiState.update { it.copy(cloudAuth = authState) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        cloudAuth = it.cloudAuth.copy(
                            isSyncing = false,
                            statusMessage = err.message ?: "Google Sign-In canceled.",
                        ),
                    )
                }
            }
        }
    }

    fun signOutCloud() {
        val next = firebaseRepo.signOut()
        _uiState.update { it.copy(cloudAuth = next) }
    }

    fun syncCloudNow() {
        if (entitlement.value.tier != AppTier.PRO) {
            _uiState.update { it.copy(destination = ChronoBeatDestination.PRO_UPGRADE) }
            return
        }
        _uiState.update { it.copy(cloudAuth = it.cloudAuth.copy(isSyncing = true)) }
        viewModelScope.launch {
            val res = firebaseRepo.syncVaultToCloud(watches.value, sessions.value)
            res.onSuccess { count ->
                val now = System.currentTimeMillis()
                prefsRepo.updateCloudSyncTimestamp(now)
                _uiState.update {
                    it.copy(
                        cloudAuth = it.cloudAuth.copy(
                            isSyncing = false,
                            statusMessage = "Synced $count records to ChronoBeat Cloud Bench.",
                        ),
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        cloudAuth = it.cloudAuth.copy(
                            isSyncing = false,
                            statusMessage = err.message ?: "Cloud sync unavailable offline.",
                        ),
                    )
                }
            }
        }
    }

    fun refreshEntitlements() = billingRepo.refreshEntitlements()

    fun launchPurchase(activity: Activity, productId: String) = billingRepo.launchPurchase(activity, productId)

    fun restorePurchases() = billingRepo.restorePurchases()

    fun setDebugProPreview(enabled: Boolean) = billingRepo.setDebugProPreview(enabled)

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
        billingRepo.clearStatusMessage()
    }

    companion object {
        const val FREE_WATCH_LIMIT = 2
        private const val KEY_DEST = "dest"
        private const val KEY_DECK = "deck"
        private const val KEY_ACTIVE_POS = "active_pos"
        private const val KEY_RECORDED_JSON = "recorded_positions_json"

        private fun formatSigned(value: Double): String {
            val sign = if (value >= 0.0) "+" else ""
            return "$sign${String.format(Locale.US, "%.1f", value)}"
        }
    }
}
