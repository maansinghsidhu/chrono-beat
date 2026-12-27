package com.northfield.chronobeat.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.northfield.chronobeat.BuildConfig
import com.northfield.chronobeat.R
import com.northfield.chronobeat.data.billing.BillingPlanUi
import com.northfield.chronobeat.data.billing.EntitlementUiState
import com.northfield.chronobeat.domain.model.AppTier

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProUpgradeScreen(
    entitlement: EntitlementUiState,
    onBack: () -> Unit,
    onSelectPlan: (String) -> Unit,
    onRestorePurchases: () -> Unit,
    onToggleDebugPro: (Boolean) -> Unit,
) {
    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.pro_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("pro_back_btn")) {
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
            if (entitlement.tier == AppTier.PRO) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                        Text(
                            text = "ChronoBeat Pro is active on this bench.",
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                }
            }

            if (entitlement.hasPendingPurchase) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Your Google Play purchase is pending settlement. " +
                            "Pro features unlock automatically once confirmed.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            ProBenefitsCard()

            entitlement.plans.forEach { plan ->
                PlanOptionCard(
                    plan = plan,
                    onClick = { onSelectPlan(plan.productId) },
                )
            }

            OutlinedButton(
                onClick = onRestorePurchases,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("restore_purchases_btn"),
            ) {
                Text("Restore Google Play Purchases")
            }

            entitlement.statusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            if (BuildConfig.DEBUG || !entitlement.isBillingAvailable) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Offline / QA Pro Preview",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "Test Pro PDF certificates, unlimited Vault, " +
                                    "and Cloud Sync when Play Store is unavailable.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = entitlement.debugProOverride,
                            onCheckedChange = onToggleDebugPro,
                            modifier = Modifier.testTag("debug_pro_switch"),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ProBenefitsCard() {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("Watchmaker Pro Bench Capabilities", style = MaterialTheme.typography.titleMedium)
            Text(
                "• Unlimited Watch Vault & multi-session drift analytics matrix",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "• Branded 6-Position COSC PDF Timing Certificate export",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "• Unlimited Gemini 2.5 Flash caliber & lift-angle photo triage",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "• Encrypted multi-device Cloud Firestore bench sync",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun PlanOptionCard(
    plan: BillingPlanUi,
    onClick: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (plan.isBestValue) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        ),
        border = if (plan.isBestValue) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("plan_card_${plan.productId}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(plan.title, style = MaterialTheme.typography.titleSmall)
                    if (plan.isBestValue) {
                        Badge(containerColor = MaterialTheme.colorScheme.primary) {
                            Text("BEST VALUE", color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
                Text(
                    text = "${plan.priceDisplay} ${plan.periodLabel}",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Button(
                onClick = onClick,
                modifier = Modifier.testTag("buy_btn_${plan.productId}"),
            ) {
                Text("Select")
            }
        }
    }
}
