package com.northfield.chronobeat.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.northfield.chronobeat.data.audio.CaptureSourceMode
import com.northfield.chronobeat.data.billing.EntitlementUiState
import com.northfield.chronobeat.data.local.BenchPreferences
import com.northfield.chronobeat.domain.export.BenchExportCodec
import com.northfield.chronobeat.domain.model.AiCaliberDiagnosis
import com.northfield.chronobeat.domain.model.TimingSessionRecord
import com.northfield.chronobeat.domain.model.WatchRecord
import com.northfield.chronobeat.ui.screens.AiCaliberTriageScreen
import com.northfield.chronobeat.ui.screens.ConsoleScreen
import com.northfield.chronobeat.ui.screens.ProUpgradeScreen
import com.northfield.chronobeat.ui.screens.SettingsScreen
import com.northfield.chronobeat.ui.screens.VaultAndAnalyticsScreen
import com.northfield.chronobeat.ui.theme.ChronoBeatTheme
import com.northfield.chronobeat.ui.viewmodel.ChronoBeatDestination
import com.northfield.chronobeat.ui.viewmodel.ChronoBeatUiState
import com.northfield.chronobeat.ui.viewmodel.ChronoBeatViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ChronoBeatAppRoot(viewModel: ChronoBeatViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val entitlement by viewModel.entitlement.collectAsStateWithLifecycle()
    val watches by viewModel.watches.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val aiHistory by viewModel.aiHistory.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = viewModel::onPermissionResult,
    )
    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            writeJsonBackup(scope, context, uri, viewModel::exportBackupJson, viewModel::showBanner)
        }
    }
    val openBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            readJsonBackup(scope, context, uri, viewModel::importBackupJson, viewModel::showBanner)
        }
    }

    LaunchedEffect(uiState.bannerMessage, entitlement.statusMessage) {
        val msg = uiState.bannerMessage ?: entitlement.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    ChronoBeatTheme(dynamicColor = prefs.dynamicColorEnabled) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .semantics { testTagsAsResourceId = true },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                DestinationRouter(
                    viewModel = viewModel,
                    uiState = uiState,
                    prefs = prefs,
                    entitlement = entitlement,
                    watches = watches,
                    sessions = sessions,
                    aiHistory = aiHistory,
                    onRequestMic = { toggleOrRequestMic(context, uiState, viewModel, micLauncher::launch) },
                    onExportBackup = {
                        runCatching {
                            createBackupLauncher.launch("chronobeat-vault-backup.json")
                        }.onFailure { viewModel.showBanner("Unable to open file saver.") }
                    },
                    onImportBackup = {
                        runCatching {
                            openBackupLauncher.launch(arrayOf("application/json"))
                        }.onFailure { viewModel.showBanner("Unable to open file picker.") }
                    },
                    onExportCsv = {
                        scope.launch {
                            runCatching {
                                shareTextFile(context, "chronobeat-sessions.csv", "text/csv", viewModel.exportAllCsv())
                            }.onFailure { viewModel.showBanner("CSV export failed: ${it.message}") }
                        }
                    },
                    onExportPdf = { session ->
                        scope.launch {
                            runCatching {
                                val file = viewModel.generatePdfCertificateFile(session)
                                shareExistingFile(context, file, "application/pdf", "Share Watchmaker Certificate")
                            }.onFailure { viewModel.showBanner("PDF export failed: ${it.message}") }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun DestinationRouter(
    viewModel: ChronoBeatViewModel,
    uiState: ChronoBeatUiState,
    prefs: BenchPreferences,
    entitlement: EntitlementUiState,
    watches: List<WatchRecord>,
    sessions: List<TimingSessionRecord>,
    aiHistory: List<AiCaliberDiagnosis>,
    onRequestMic: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onExportCsv: () -> Unit,
    onExportPdf: (TimingSessionRecord) -> Unit,
) {
    val context = LocalContext.current
    when (uiState.destination) {
        ChronoBeatDestination.CONSOLE -> ConsoleScreen(
            uiState = uiState,
            prefs = prefs,
            tier = entitlement.tier,
            sessions = sessions,
            onNavigate = viewModel::navigateTo,
            onSelectDeckTab = viewModel::selectDeckTab,
            onToggleCapture = viewModel::toggleCapture,
            onResetTrace = viewModel::resetTrace,
            onRequestMicSource = onRequestMic,
            onNoiseGateChange = viewModel::updateNoiseGate,
            onSelectPosition = viewModel::selectPosition,
            onRecordPosition = viewModel::recordCurrentPosition,
            onClearPositions = viewModel::clearRecordedPositions,
            onSaveSession = { viewModel.saveSessionToLog() },
            onSelectCaliberPreset = viewModel::selectCaliberPreset,
            onLiftAngleChange = viewModel::updateLiftAngle,
            onManualBphChange = viewModel::updateManualBphOverride,
            onMicGainChange = viewModel::updateMicGainProfile,
            onExportCsv = onExportCsv,
            onExportSessionText = { session -> sharePlainSummary(context, session, viewModel::showBanner) },
            onExportSessionPdf = onExportPdf,
            onDeleteSession = viewModel::deleteSession,
        )
        ChronoBeatDestination.VAULT -> VaultAndAnalyticsScreen(
            watches = watches,
            sessions = sessions,
            activeWatchId = prefs.activeWatchId,
            tier = entitlement.tier,
            onBack = { viewModel.navigateTo(ChronoBeatDestination.CONSOLE) },
            onSaveWatch = viewModel::saveWatchToVault,
            onActivateWatch = viewModel::activateWatch,
            onDeleteWatch = viewModel::deleteWatch,
            onExportJsonBackup = onExportBackup,
            onImportJsonBackup = onImportBackup,
            onOpenProUpgrade = { viewModel.navigateTo(ChronoBeatDestination.PRO_UPGRADE) },
        )
        ChronoBeatDestination.AI_TRIAGE -> AiCaliberTriageScreen(
            tier = entitlement.tier,
            isLoading = uiState.aiLoading,
            latestDiagnosis = uiState.latestAiDiagnosis,
            history = aiHistory,
            onBack = { viewModel.navigateTo(ChronoBeatDestination.CONSOLE) },
            onRunAnalysis = viewModel::runAiCaliberAnalysis,
            onApplyDiagnosis = viewModel::applyAiCaliberToBench,
            onOpenProUpgrade = { viewModel.navigateTo(ChronoBeatDestination.PRO_UPGRADE) },
        )
        ChronoBeatDestination.PRO_UPGRADE -> ProUpgradeScreen(
            entitlement = entitlement,
            onBack = { viewModel.navigateTo(ChronoBeatDestination.CONSOLE) },
            onSelectPlan = { productId ->
                (context as? Activity)?.let { viewModel.launchPurchase(it, productId) }
            },
            onRestorePurchases = viewModel::restorePurchases,
            onToggleDebugPro = viewModel::setDebugProPreview,
        )
        ChronoBeatDestination.SETTINGS -> SettingsScreen(
            prefs = prefs,
            cloudAuth = uiState.cloudAuth,
            onBack = { viewModel.navigateTo(ChronoBeatDestination.CONSOLE) },
            onDynamicColorChange = viewModel::setDynamicColor,
            onSignInGoogle = {
                (context as? Activity)?.let { viewModel.signInWithGoogle(it) }
            },
            onSignOutGoogle = viewModel::signOutCloud,
            onSyncCloudNow = viewModel::syncCloudNow,
            onExportJsonBackup = onExportBackup,
            onImportJsonBackup = onImportBackup,
            onOpenPrivacyPolicy = { openPrivacyPolicy(context, viewModel::showBanner) },
        )
    }
}

private fun toggleOrRequestMic(
    context: Context,
    uiState: ChronoBeatUiState,
    viewModel: ChronoBeatViewModel,
    requestPermission: (String) -> Unit,
) {
    if (uiState.sourceMode == CaptureSourceMode.LIVE_MICROPHONE) {
        viewModel.setSourceMode(CaptureSourceMode.BENCH_SIMULATOR)
        return
    }
    val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO,
    ) == PackageManager.PERMISSION_GRANTED
    if (granted) {
        viewModel.onPermissionResult(true)
    } else {
        requestPermission(Manifest.permission.RECORD_AUDIO)
    }
}

private fun writeJsonBackup(
    scope: CoroutineScope,
    context: Context,
    uri: Uri,
    exportProvider: () -> String,
    onError: (String) -> Unit,
) {
    scope.launch(Dispatchers.IO) {
        runCatching {
            val payload = exportProvider()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
            } ?: error("Output stream unavailable.")
        }.onFailure { err ->
            onError("Backup export failed: ${err.message}")
        }
    }
}

private fun readJsonBackup(
    scope: CoroutineScope,
    context: Context,
    uri: Uri,
    importer: (String) -> Unit,
    onError: (String) -> Unit,
) {
    scope.launch(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use { input ->
                readBoundedUtf8(input, BenchExportCodec.MAX_IMPORT_BYTES + 1)
            } ?: error("Unable to read backup file.")
            importer(text)
        }.onFailure { err ->
            onError("Backup import failed: ${err.message}")
        }
    }
}

private fun readBoundedUtf8(input: InputStream, maxBytes: Int): String {
    val buffer = ByteArray(8192)
    val out = ByteArrayOutputStream()
    var remaining = maxBytes
    while (remaining > 0) {
        val read = input.read(buffer, 0, minOf(buffer.size, remaining))
        if (read <= 0) break
        out.write(buffer, 0, read)
        remaining -= read
    }
    return String(out.toByteArray(), Charsets.UTF_8)
}

private fun sharePlainSummary(
    context: Context,
    session: TimingSessionRecord,
    onError: (String) -> Unit,
) {
    runCatching {
        val text = BenchExportCodec.exportPlainTextSummary(session)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Timing Summary"))
    }.onFailure { err ->
        onError("Share unavailable: ${err.message}")
    }
}

private fun openPrivacyPolicy(context: Context, onError: (String) -> Unit) {
    runCatching {
        val uri = Uri.parse(
            "https://maansinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#chrono-beat",
        )
        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW, uri), "Open Privacy Policy"))
    }.onFailure { err ->
        onError("No browser available: ${err.message}")
    }
}

private suspend fun shareTextFile(
    context: Context,
    fileName: String,
    mimeType: String,
    content: String,
) {
    val file = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        File(dir, fileName).apply { writeText(content, Charsets.UTF_8) }
    }
    shareExistingFile(context, file, mimeType, "Share ChronoBeat Export")
}

private fun shareExistingFile(
    context: Context,
    file: File,
    mimeType: String,
    chooserTitle: String,
) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, chooserTitle))
}
