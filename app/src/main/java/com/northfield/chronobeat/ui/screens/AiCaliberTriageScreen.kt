package com.northfield.chronobeat.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.chronobeat.R
import com.northfield.chronobeat.domain.model.AiCaliberDiagnosis
import com.northfield.chronobeat.domain.model.AppTier

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiCaliberTriageScreen(
    tier: AppTier,
    isLoading: Boolean,
    latestDiagnosis: AiCaliberDiagnosis?,
    history: List<AiCaliberDiagnosis>,
    onBack: () -> Unit,
    onRunAnalysis: (query: String, bitmap: Bitmap?) -> Unit,
    onApplyDiagnosis: (AiCaliberDiagnosis) -> Unit,
    onOpenProUpgrade: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var queryText by rememberSaveable { mutableStateOf("") }
    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var photoLabel by rememberSaveable { mutableStateOf("No dial/caseback photo selected") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            selectedBitmap = decodeScaledBitmap(context, uri)
            photoLabel = if (selectedBitmap != null) "Photo ready for Gemini analysis" else "Unable to decode photo"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ai_triage_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ai_back_btn")) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Identify probable watch caliber, factory lift angle, COSC tolerance, " +
                    "and regulation triage using Firebase AI Logic (gemini-2.5-flash).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = queryText,
                onValueChange = { queryText = it },
                label = { Text("Reference or caliber markings (e.g. Omega 8800, NH35A)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_query_input"),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.testTag("ai_pick_photo_btn"),
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick Photo")
                }

                Button(
                    onClick = {
                        if (tier == AppTier.PRO || history.isEmpty()) {
                            onRunAnalysis(queryText, selectedBitmap)
                        } else {
                            onOpenProUpgrade()
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier.testTag("ai_analyze_btn"),
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (tier == AppTier.PRO || history.isEmpty()) "Analyze Caliber" else "Pro Unlimited")
                    }
                }
            }

            Text(
                text = photoLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val activeCard = latestDiagnosis ?: history.firstOrNull()
            if (activeCard != null) {
                DiagnosisResultCard(
                    diagnosis = activeCard,
                    onApply = { onApplyDiagnosis(activeCard) },
                )
            }
        }
    }
}

@Composable
private fun DiagnosisResultCard(
    diagnosis: AiCaliberDiagnosis,
    onApply: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_diagnosis_card"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = diagnosis.caliberGuess,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = "${diagnosis.probableBph} BPH · Lift Angle ${diagnosis.recommendedLiftAngleDeg.toInt()}° · " +
                    "Tolerance ${diagnosis.coscToleranceText}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = diagnosis.regulationAdvice,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = if (diagnosis.isLiveGemini) {
                    "Source: Live Firebase AI Logic (gemini-2.5-flash) · ${diagnosis.confidenceLabel}"
                } else {
                    "Source: Offline Horological Reference (${diagnosis.confidenceLabel})"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilledTonalButton(
                onClick = onApply,
                modifier = Modifier.testTag("ai_apply_btn"),
            ) {
                Text("Apply BPH & Lift Angle to Bench")
            }
        }
    }
}

private fun decodeScaledBitmap(context: android.content.Context, uri: Uri): Bitmap? = runCatching {
    val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source)
    } else {
        @Suppress("DEPRECATION")
        MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
    }
    val maxSide = 1024
    if (raw.width <= maxSide && raw.height <= maxSide) {
        raw
    } else {
        val scale = maxSide.toFloat() / maxOf(raw.width, raw.height).toFloat()
        Bitmap.createScaledBitmap(
            raw,
            (raw.width * scale).toInt().coerceAtLeast(1),
            (raw.height * scale).toInt().coerceAtLeast(1),
            true,
        )
    }
}.getOrNull()
