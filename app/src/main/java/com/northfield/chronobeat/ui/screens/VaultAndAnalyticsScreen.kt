package com.northfield.chronobeat.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.chronobeat.R
import com.northfield.chronobeat.domain.model.AppTier
import com.northfield.chronobeat.domain.model.TimingSessionRecord
import com.northfield.chronobeat.domain.model.WatchRecord
import com.northfield.chronobeat.ui.viewmodel.ChronoBeatViewModel
import com.northfield.chronobeat.ui.viewmodel.WatchDraft
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultAndAnalyticsScreen(
    watches: List<WatchRecord>,
    sessions: List<TimingSessionRecord>,
    activeWatchId: String?,
    tier: AppTier,
    onBack: () -> Unit,
    onSaveWatch: (WatchDraft) -> Boolean,
    onActivateWatch: (WatchRecord) -> Unit,
    onDeleteWatch: (String) -> Unit,
    onExportJsonBackup: () -> Unit,
    onImportJsonBackup: () -> Unit,
    onOpenProUpgrade: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteWatchId by rememberSaveable { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.vault_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("vault_back_btn")) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onExportJsonBackup, modifier = Modifier.testTag("vault_export_json_btn")) {
                        Icon(Icons.Outlined.Upload, contentDescription = "Export JSON backup")
                    }
                    IconButton(onClick = onImportJsonBackup, modifier = Modifier.testTag("vault_import_json_btn")) {
                        Icon(Icons.Outlined.Download, contentDescription = "Import JSON backup")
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val limitText = if (tier == AppTier.PRO) {
                    "Unlimited Vault (Pro)"
                } else {
                    "${watches.size}/${ChronoBeatViewModel.FREE_WATCH_LIMIT} Free Slots"
                }
                Text(limitText, style = MaterialTheme.typography.titleSmall)
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_watch_btn"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Watch")
                }
            }

            if (watches.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.empty_vault_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            } else {
                watches.forEach { watch ->
                    WatchVaultCard(
                        watch = watch,
                        isActive = watch.id == activeWatchId,
                        onArmBench = { onActivateWatch(watch) },
                        onDelete = { pendingDeleteWatchId = watch.id },
                    )
                }
            }

            DriftMatrixSection(
                sessions = sessions,
                isPro = tier == AppTier.PRO,
                onUpgradeToPro = onOpenProUpgrade,
            )
        }
    }

    if (showAddDialog) {
        AddWatchDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { draft ->
                if (onSaveWatch(draft)) showAddDialog = false
            },
        )
    }

    pendingDeleteWatchId?.let { targetId ->
        val target = watches.firstOrNull { it.id == targetId }
        if (target != null) {
            AlertDialog(
                onDismissRequest = { pendingDeleteWatchId = null },
                title = { Text("Remove ${target.name}?") },
                text = { Text("This deletes the watch profile from your local Watch Vault.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDeleteWatch(target.id)
                            pendingDeleteWatchId = null
                        },
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteWatchId = null }) {
                        Text("Cancel")
                    }
                },
            )
        }
    }
}

@Composable
private fun WatchVaultCard(
    watch: WatchRecord,
    isActive: Boolean,
    onArmBench: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        ),
        modifier = Modifier.fillMaxWidth(),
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
                    Text(watch.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${watch.brand.ifBlank { "Mechanical" }} · ${watch.caliberName} · " +
                            "${watch.bph} BPH · ${watch.liftAngleDeg.toInt()}°",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete watch")
                }
            }
            if (watch.lastServiceDateText.isNotBlank()) {
                Text(
                    "Last Service: ${watch.lastServiceDateText}",
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            FilledTonalButton(onClick = onArmBench) {
                Text(if (isActive) "Active on Bench" else "Arm Bench")
            }
        }
    }
}

@Composable
private fun DriftMatrixSection(
    sessions: List<TimingSessionRecord>,
    isPro: Boolean,
    onUpgradeToPro: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Positional Delta & Drift Analytics", style = MaterialTheme.typography.titleSmall)
            if (!isPro) {
                Text(
                    "Unlock historical multi-session rate drift trends and positional matrix " +
                        "comparison with ChronoBeat Pro.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = onUpgradeToPro) {
                    Text("Explore Pro Analytics")
                }
            } else if (sessions.isEmpty()) {
                Text(
                    "Record timing sessions on the console to populate the positional delta matrix.",
                    style = MaterialTheme.typography.bodySmall,
                )
            } else {
                sessions.take(5).forEach { s ->
                    val sign = if (s.meanRateSecPerDay >= 0) "+" else ""
                    Text(
                        "${s.watchName}: $sign${String.format(Locale.US, "%.1f", s.meanRateSecPerDay)} s/d " +
                            "(Δ ${String.format(Locale.US, "%.1f", s.positionalDeltaSecPerDay)} s/d, " +
                            "Beat ${String.format(Locale.US, "%.1f", s.maxBeatErrorMs)} ms)",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun AddWatchDialog(
    onDismiss: () -> Unit,
    onConfirm: (WatchDraft) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var brand by rememberSaveable { mutableStateOf("") }
    var caliber by rememberSaveable { mutableStateOf("NH35A") }
    var bphText by rememberSaveable { mutableStateOf("21600") }
    var liftText by rememberSaveable { mutableStateOf("53") }
    var serviceDate by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Watch to Vault") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Watch Name (e.g. SKX007)") },
                    singleLine = true,
                    modifier = Modifier.testTag("watch_name_input"),
                )
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("Brand") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = caliber,
                    onValueChange = { caliber = it },
                    label = { Text("Caliber") },
                    singleLine = true,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bphText,
                        onValueChange = { bphText = it.filter(Char::isDigit) },
                        label = { Text("BPH") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = liftText,
                        onValueChange = { liftText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Lift°") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = serviceDate,
                    onValueChange = { serviceDate = it },
                    label = { Text("Last Service (YYYY-MM)") },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val bph = bphText.toIntOrNull() ?: 21600
                    val lift = liftText.toDoubleOrNull() ?: 53.0
                    onConfirm(
                        WatchDraft(
                            name = name,
                            brand = brand,
                            caliberName = caliber,
                            bph = bph,
                            liftAngleDeg = lift,
                            serviceDate = serviceDate,
                        ),
                    )
                },
                modifier = Modifier.testTag("confirm_add_watch_btn"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
