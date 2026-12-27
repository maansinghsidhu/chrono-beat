package com.northfield.chronobeat.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Badge
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.northfield.chronobeat.R
import com.northfield.chronobeat.data.audio.CaptureSourceMode
import com.northfield.chronobeat.data.local.BenchPreferences
import com.northfield.chronobeat.domain.model.AppTier
import com.northfield.chronobeat.domain.model.MicGainProfile
import com.northfield.chronobeat.domain.model.TimegrapherFrame
import com.northfield.chronobeat.domain.model.TimingSessionRecord
import com.northfield.chronobeat.domain.model.WatchPosition
import com.northfield.chronobeat.ui.components.TimegrapherCanvas
import com.northfield.chronobeat.ui.viewmodel.BenchDeckTab
import com.northfield.chronobeat.ui.viewmodel.ChronoBeatDestination
import com.northfield.chronobeat.ui.viewmodel.ChronoBeatUiState
import java.util.Locale

@Composable
fun ConsoleScreen(
    uiState: ChronoBeatUiState,
    prefs: BenchPreferences,
    tier: AppTier,
    sessions: List<TimingSessionRecord>,
    onNavigate: (ChronoBeatDestination) -> Unit,
    onSelectDeckTab: (BenchDeckTab) -> Unit,
    onToggleCapture: () -> Unit,
    onResetTrace: () -> Unit,
    onRequestMicSource: () -> Unit,
    onNoiseGateChange: (Float) -> Unit,
    onSelectPosition: (WatchPosition) -> Unit,
    onRecordPosition: () -> Unit,
    onClearPositions: () -> Unit,
    onSaveSession: () -> Unit,
    onSelectCaliberPreset: (com.northfield.chronobeat.domain.model.CaliberPreset) -> Unit,
    onLiftAngleChange: (Double) -> Unit,
    onManualBphChange: (Int?) -> Unit,
    onMicGainChange: (MicGainProfile) -> Unit,
    onExportCsv: () -> Unit,
    onExportSessionText: (TimingSessionRecord) -> Unit,
    onExportSessionPdf: (TimingSessionRecord) -> Unit,
    onDeleteSession: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        BenchHeader(
            uiState = uiState,
            tier = tier,
            onNavigate = onNavigate,
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
        ) {
            val isExpandedSplit = maxWidth >= 600.dp
            if (isExpandedSplit) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OscilloscopeAndHudPane(
                            uiState = uiState,
                            prefs = prefs,
                            onToggleCapture = onToggleCapture,
                            onResetTrace = onResetTrace,
                            onRequestMicSource = onRequestMicSource,
                            onNoiseGateChange = onNoiseGateChange,
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        EscapementBenchDeck(
                            uiState = uiState,
                            prefs = prefs,
                            tier = tier,
                            sessions = sessions,
                            onSelectDeckTab = onSelectDeckTab,
                            onSelectPosition = onSelectPosition,
                            onRecordPosition = onRecordPosition,
                            onClearPositions = onClearPositions,
                            onSaveSession = onSaveSession,
                            onSelectCaliberPreset = onSelectCaliberPreset,
                            onLiftAngleChange = onLiftAngleChange,
                            onManualBphChange = onManualBphChange,
                            onMicGainChange = onMicGainChange,
                            onExportCsv = onExportCsv,
                            onExportSessionText = onExportSessionText,
                            onExportSessionPdf = onExportSessionPdf,
                            onDeleteSession = onDeleteSession,
                            onUpgradeToPro = { onNavigate(ChronoBeatDestination.PRO_UPGRADE) },
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OscilloscopeAndHudPane(
                        uiState = uiState,
                        prefs = prefs,
                        onToggleCapture = onToggleCapture,
                        onResetTrace = onResetTrace,
                        onRequestMicSource = onRequestMicSource,
                        onNoiseGateChange = onNoiseGateChange,
                    )
                    EscapementBenchDeck(
                        uiState = uiState,
                        prefs = prefs,
                        tier = tier,
                        sessions = sessions,
                        onSelectDeckTab = onSelectDeckTab,
                        onSelectPosition = onSelectPosition,
                        onRecordPosition = onRecordPosition,
                        onClearPositions = onClearPositions,
                        onSaveSession = onSaveSession,
                        onSelectCaliberPreset = onSelectCaliberPreset,
                        onLiftAngleChange = onLiftAngleChange,
                        onManualBphChange = onManualBphChange,
                        onMicGainChange = onMicGainChange,
                        onExportCsv = onExportCsv,
                        onExportSessionText = onExportSessionText,
                        onExportSessionPdf = onExportSessionPdf,
                        onDeleteSession = onDeleteSession,
                        onUpgradeToPro = { onNavigate(ChronoBeatDestination.PRO_UPGRADE) },
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
private fun BenchHeader(
    uiState: ChronoBeatUiState,
    tier: AppTier,
    onNavigate: (ChronoBeatDestination) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.brand_header),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (tier == AppTier.PRO) {
                        Badge(containerColor = MaterialTheme.colorScheme.primary) {
                            Text(
                                text = stringResource(R.string.pro_badge),
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(
                        R.string.caliber_bph_fmt,
                        uiState.selectedCaliber.name,
                        uiState.frame.activeBph,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onNavigate(ChronoBeatDestination.VAULT) },
                    modifier = Modifier.testTag("nav_vault_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Watch,
                        contentDescription = stringResource(R.string.cd_watch_vault),
                    )
                }
                IconButton(
                    onClick = { onNavigate(ChronoBeatDestination.AI_TRIAGE) },
                    modifier = Modifier.testTag("nav_ai_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = stringResource(R.string.cd_ai_lookup),
                    )
                }
                IconButton(
                    onClick = { onNavigate(ChronoBeatDestination.PRO_UPGRADE) },
                    modifier = Modifier.testTag("nav_pro_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WorkspacePremium,
                        contentDescription = stringResource(R.string.cd_pro_upgrade),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = { onNavigate(ChronoBeatDestination.SETTINGS) },
                    modifier = Modifier.testTag("nav_settings_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OscilloscopeAndHudPane(
    uiState: ChronoBeatUiState,
    prefs: BenchPreferences,
    onToggleCapture: () -> Unit,
    onResetTrace: () -> Unit,
    onRequestMicSource: () -> Unit,
    onNoiseGateChange: (Float) -> Unit,
) {
    Spacer(modifier = Modifier.height(6.dp))
    TimegrapherCanvas(
        frame = uiState.frame,
        noiseGateThreshold = prefs.noiseGateThreshold,
        onNoiseGateChange = onNoiseGateChange,
    )

    MetricHudStrip(frame = uiState.frame, liftAngleDeg = prefs.liftAngleDeg)

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilledTonalButton(
            onClick = onToggleCapture,
            modifier = Modifier.testTag("capture_toggle_btn"),
        ) {
            Icon(
                imageVector = if (uiState.isCapturing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                contentDescription = null,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                if (uiState.isCapturing) stringResource(R.string.btn_pause) else stringResource(R.string.btn_run),
            )
        }

        FilledTonalIconButton(
            onClick = onResetTrace,
            modifier = Modifier.testTag("reset_trace_btn"),
        ) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = stringResource(R.string.cd_reset_trace),
            )
        }

        FilledTonalButton(
            onClick = onRequestMicSource,
            modifier = Modifier.testTag("source_mode_btn"),
        ) {
            Icon(imageVector = Icons.Outlined.Mic, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (uiState.sourceMode == CaptureSourceMode.LIVE_MICROPHONE) {
                    stringResource(R.string.source_live_mic)
                } else {
                    stringResource(R.string.source_bench_ref)
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MetricHudStrip(frame: TimegrapherFrame, liftAngleDeg: Double) {
    val rateSign = if (frame.rateSecPerDay >= 0) "+" else ""
    val rateValue = "$rateSign${String.format(Locale.US, "%.1f", frame.rateSecPerDay)}"
    val beatErrValue = String.format(Locale.US, "%.1f", frame.beatErrorMs)
    val ampValue = if (frame.amplitudeDeg > 0) "${frame.amplitudeDeg.toInt()}°" else "--"

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HudTile(
            label = stringResource(R.string.hud_rate),
            value = stringResource(R.string.hud_rate_value_fmt, rateValue),
            highlight = true,
            modifier = Modifier
                .widthIn(min = 104.dp)
                .weight(1f, fill = true)
                .testTag("hud_rate_value"),
        )
        HudTile(
            label = stringResource(R.string.hud_beat_error),
            value = stringResource(R.string.hud_beat_err_value_fmt, beatErrValue),
            highlight = false,
            modifier = Modifier
                .widthIn(min = 104.dp)
                .weight(1f, fill = true)
                .testTag("hud_beat_error_value"),
        )
        HudTile(
            label = stringResource(
                R.string.hud_amplitude_title_fmt,
                stringResource(R.string.hud_amplitude),
                liftAngleDeg.toInt(),
            ),
            value = ampValue,
            highlight = false,
            modifier = Modifier
                .widthIn(min = 104.dp)
                .weight(1f, fill = true)
                .testTag("hud_amplitude_value"),
        )
    }
}

@Composable
private fun HudTile(
    label: String,
    value: String,
    highlight: Boolean,
    modifier: Modifier = Modifier,
) {
    val bg = if (highlight) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val fg = if (highlight) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EscapementBenchDeck(
    uiState: ChronoBeatUiState,
    prefs: BenchPreferences,
    tier: AppTier,
    sessions: List<TimingSessionRecord>,
    onSelectDeckTab: (BenchDeckTab) -> Unit,
    onSelectPosition: (WatchPosition) -> Unit,
    onRecordPosition: () -> Unit,
    onClearPositions: () -> Unit,
    onSaveSession: () -> Unit,
    onSelectCaliberPreset: (com.northfield.chronobeat.domain.model.CaliberPreset) -> Unit,
    onLiftAngleChange: (Double) -> Unit,
    onManualBphChange: (Int?) -> Unit,
    onMicGainChange: (MicGainProfile) -> Unit,
    onExportCsv: () -> Unit,
    onExportSessionText: (TimingSessionRecord) -> Unit,
    onExportSessionPdf: (TimingSessionRecord) -> Unit,
    onDeleteSession: (String) -> Unit,
    onUpgradeToPro: () -> Unit,
) {
    val tabs = listOf(
        BenchDeckTab.COSC_WORKFLOW to stringResource(R.string.deck_cosc),
        BenchDeckTab.CALIBER_GAIN to stringResource(R.string.deck_caliber),
        BenchDeckTab.SESSION_LOG to stringResource(R.string.deck_log),
    )
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        tabs.forEachIndexed { index, (tab, title) ->
            SegmentedButton(
                selected = uiState.deckTab == tab,
                onClick = { onSelectDeckTab(tab) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                modifier = Modifier.testTag("deck_tab_${tab.name.lowercase()}"),
            ) {
                Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }

    when (uiState.deckTab) {
        BenchDeckTab.COSC_WORKFLOW -> CoscWorkflowDeckPanel(
            uiState = uiState,
            onSelectPosition = onSelectPosition,
            onRecordPosition = onRecordPosition,
            onClearPositions = onClearPositions,
            onSaveSession = onSaveSession,
        )
        BenchDeckTab.CALIBER_GAIN -> CaliberAndGainDeckPanel(
            uiState = uiState,
            prefs = prefs,
            onSelectCaliberPreset = onSelectCaliberPreset,
            onLiftAngleChange = onLiftAngleChange,
            onManualBphChange = onManualBphChange,
            onMicGainChange = onMicGainChange,
        )
        BenchDeckTab.SESSION_LOG -> SessionLogDeckPanel(
            sessions = sessions,
            tier = tier,
            onExportCsv = onExportCsv,
            onExportSessionText = onExportSessionText,
            onExportSessionPdf = onExportSessionPdf,
            onDeleteSession = onDeleteSession,
            onUpgradeToPro = onUpgradeToPro,
        )
    }
}
