package com.northfield.chronobeat.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.chronobeat.R
import com.northfield.chronobeat.data.local.BenchPreferences
import com.northfield.chronobeat.domain.model.AppTier
import com.northfield.chronobeat.domain.model.CaliberCatalog
import com.northfield.chronobeat.domain.model.CaliberPreset
import com.northfield.chronobeat.domain.model.MicGainProfile
import com.northfield.chronobeat.domain.model.TimingSessionRecord
import com.northfield.chronobeat.domain.model.WatchPosition
import com.northfield.chronobeat.ui.viewmodel.ChronoBeatUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CoscWorkflowDeckPanel(
    uiState: ChronoBeatUiState,
    onSelectPosition: (WatchPosition) -> Unit,
    onRecordPosition: () -> Unit,
    onClearPositions: () -> Unit,
    onSaveSession: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val pos = uiState.activePosition
        Text(
            text = stringResource(R.string.pos_heading_fmt, pos.code, pos.title, pos.subtitle),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            WatchPosition.entries.forEach { pos ->
                val recorded = uiState.recordedPositions[pos]
                FilterChip(
                    selected = uiState.activePosition == pos,
                    onClick = { onSelectPosition(pos) },
                    label = {
                        val suffix = recorded?.let {
                            val s = if (it.rateSecPerDay >= 0) "+" else ""
                            " ($s${String.format(Locale.US, "%.1f", it.rateSecPerDay)})"
                        }.orEmpty()
                        Text("${pos.code}$suffix")
                    },
                    leadingIcon = if (recorded != null) {
                        {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                            )
                        }
                    } else {
                        null
                    },
                    modifier = Modifier.testTag("pos_chip_${pos.code}"),
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onRecordPosition,
                modifier = Modifier.testTag("record_position_btn"),
            ) {
                Text(stringResource(R.string.btn_record_pos_fmt, uiState.activePosition.code))
            }
            FilledTonalButton(
                onClick = onSaveSession,
                enabled = uiState.recordedPositions.isNotEmpty(),
                modifier = Modifier.testTag("save_session_btn"),
            ) {
                Icon(Icons.Outlined.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.btn_save_session))
            }
            OutlinedButton(
                onClick = onClearPositions,
                enabled = uiState.recordedPositions.isNotEmpty(),
                modifier = Modifier.testTag("clear_positions_btn"),
            ) {
                Text(stringResource(R.string.btn_clear))
            }
        }

        val summary = uiState.coscSummary
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.cosc_summary_title_fmt, summary.completedCount),
                    style = MaterialTheme.typography.titleSmall,
                )
                val meanSign = if (summary.meanRateSecPerDay >= 0) "+" else ""
                Text(
                    text = stringResource(
                        R.string.cosc_summary_metrics_fmt,
                        "$meanSign${String.format(Locale.US, "%.1f", summary.meanRateSecPerDay)}",
                        String.format(Locale.US, "%.1f", summary.positionalDeltaSecPerDay),
                        String.format(Locale.US, "%.1f", summary.maxBeatErrorMs),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = summary.verdictLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (summary.coscPassed) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.secondary
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CaliberAndGainDeckPanel(
    uiState: ChronoBeatUiState,
    prefs: BenchPreferences,
    onSelectCaliberPreset: (CaliberPreset) -> Unit,
    onLiftAngleChange: (Double) -> Unit,
    onManualBphChange: (Int?) -> Unit,
    onMicGainChange: (MicGainProfile) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = stringResource(R.string.caliber_presets_heading),
            style = MaterialTheme.typography.titleSmall,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CaliberCatalog.presets.forEach { preset ->
                FilterChip(
                    selected = uiState.selectedCaliber.id == preset.id,
                    onClick = { onSelectCaliberPreset(preset) },
                    label = {
                        Text(
                            stringResource(
                                R.string.caliber_chip_fmt,
                                preset.name,
                                preset.liftAngleDeg.toInt(),
                            ),
                        )
                    },
                    modifier = Modifier.testTag("caliber_chip_${preset.id}"),
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.lift_angle_label),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(
                            R.string.lift_angle_value_fmt,
                            String.format(Locale.US, "%.1f", prefs.liftAngleDeg),
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("lift_angle_value"),
                    )
                }
                Slider(
                    value = prefs.liftAngleDeg.toFloat(),
                    onValueChange = { onLiftAngleChange(it.toDouble()) },
                    valueRange = 30f..68f,
                    modifier = Modifier.testTag("lift_angle_slider"),
                )
                Text(
                    text = uiState.selectedCaliber.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Text(
            text = stringResource(R.string.bph_override_label),
            style = MaterialTheme.typography.titleSmall,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                selected = prefs.manualBphOverride == null,
                onClick = { onManualBphChange(null) },
                label = { Text(stringResource(R.string.bph_auto)) },
                modifier = Modifier.testTag("bph_auto_chip"),
            )
            CaliberCatalog.supportedBphRates.forEach { bph ->
                FilterChip(
                    selected = prefs.manualBphOverride == bph,
                    onClick = { onManualBphChange(bph) },
                    label = { Text("$bph") },
                    modifier = Modifier.testTag("bph_chip_$bph"),
                )
            }
        }

        Text(
            text = stringResource(R.string.mic_gain_label),
            style = MaterialTheme.typography.titleSmall,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MicGainProfile.entries.forEach { profile ->
                FilterChip(
                    selected = prefs.micGainProfile == profile,
                    onClick = { onMicGainChange(profile) },
                    label = { Text(profile.label) },
                    modifier = Modifier.testTag("gain_chip_${profile.id}"),
                )
            }
        }
    }
}

@Composable
fun SessionLogDeckPanel(
    sessions: List<TimingSessionRecord>,
    tier: AppTier,
    onExportCsv: () -> Unit,
    onExportSessionText: (TimingSessionRecord) -> Unit,
    onExportSessionPdf: (TimingSessionRecord) -> Unit,
    onDeleteSession: (String) -> Unit,
    onUpgradeToPro: () -> Unit,
) {
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.saved_sessions_title_fmt, sessions.size),
                style = MaterialTheme.typography.titleSmall,
            )
            FilledTonalButton(
                onClick = onExportCsv,
                enabled = sessions.isNotEmpty(),
                modifier = Modifier.testTag("export_csv_btn"),
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.btn_export_csv))
            }
        }

        if (sessions.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.empty_sessions_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp),
                )
            }
        } else {
            sessions.forEach { session ->
                SessionHistoryCard(
                    session = session,
                    isPro = tier == AppTier.PRO,
                    onExportText = { onExportSessionText(session) },
                    onExportPdf = {
                        if (tier == AppTier.PRO) onExportSessionPdf(session) else onUpgradeToPro()
                    },
                    onRequestDelete = { pendingDeleteId = session.id },
                )
            }
        }
    }

    pendingDeleteId?.let { targetId ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text(stringResource(R.string.dialog_delete_session_title)) },
            text = { Text(stringResource(R.string.dialog_delete_session_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSession(targetId)
                        pendingDeleteId = null
                    },
                ) {
                    Text(stringResource(R.string.btn_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SessionHistoryCard(
    session: TimingSessionRecord,
    isPro: Boolean,
    onExportText: () -> Unit,
    onExportPdf: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val sign = if (session.meanRateSecPerDay >= 0) "+" else ""
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("session_card_${session.id}"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(session.watchName, style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(
                            R.string.session_meta_fmt,
                            session.caliberName,
                            session.bph,
                            session.positions.size,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onRequestDelete) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_session),
                    )
                }
            }
            Text(
                text = stringResource(
                    R.string.session_metrics_fmt,
                    "$sign${String.format(Locale.US, "%.1f", session.meanRateSecPerDay)}",
                    String.format(Locale.US, "%.1f", session.positionalDeltaSecPerDay),
                    session.meanAmplitudeDeg.toInt(),
                ),
                style = MaterialTheme.typography.labelMedium,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onExportText) {
                    Icon(Icons.Outlined.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.btn_share_text))
                }
                FilledTonalButton(onClick = onExportPdf) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        if (isPro) {
                            stringResource(R.string.btn_pdf_certificate)
                        } else {
                            stringResource(R.string.btn_pdf_pro)
                        },
                    )
                }
            }
        }
    }
}
