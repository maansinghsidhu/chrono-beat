package com.northfield.chronobeat.data.billing

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.northfield.chronobeat.BuildConfig
import com.northfield.chronobeat.data.local.BenchPreferencesRepository
import com.northfield.chronobeat.domain.model.AppTier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BillingPlanUi(
    val productId: String,
    val title: String,
    val priceDisplay: String,
    val periodLabel: String,
    val isBestValue: Boolean = false,
    val isSubscription: Boolean = true,
)

data class EntitlementUiState(
    val tier: AppTier = AppTier.FREE,
    val activePlayEntitlement: Boolean = false,
    val debugProOverride: Boolean = false,
    val isBillingAvailable: Boolean = false,
    val hasPendingPurchase: Boolean = false,
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val plans: List<BillingPlanUi> = defaultFallbackPlans(),
) {
    companion object {
        fun defaultFallbackPlans(): List<BillingPlanUi> = listOf(
            BillingPlanUi(
                productId = PlayBillingIds.PRO_YEARLY,
                title = "ChronoBeat Pro Annual",
                priceDisplay = "$29.99",
                periodLabel = "/ year",
                isBestValue = true,
                isSubscription = true,
            ),
            BillingPlanUi(
                productId = PlayBillingIds.PRO_MONTHLY,
                title = "ChronoBeat Pro Monthly",
                priceDisplay = "$4.99",
                periodLabel = "/ month",
                isBestValue = false,
                isSubscription = true,
            ),
            BillingPlanUi(
                productId = PlayBillingIds.PRO_LIFETIME,
                title = "ChronoBeat Pro Lifetime",
                priceDisplay = "$59.99",
                periodLabel = "one-time",
                isBestValue = false,
                isSubscription = false,
            ),
        )
    }
}

object PlayBillingIds {
    const val PRO_MONTHLY = "chronobeat_pro_monthly"
    const val PRO_YEARLY = "chronobeat_pro_yearly"
    const val PRO_LIFETIME = "chronobeat_pro_lifetime"

    val subscriptionIds = listOf(PRO_MONTHLY, PRO_YEARLY)
    val oneTimeIds = listOf(PRO_LIFETIME)
}

interface EntitlementRepository {
    val state: StateFlow<EntitlementUiState>
    fun initialize()
    fun refreshEntitlements()
    fun launchPurchase(activity: Activity, productId: String)
    fun restorePurchases()
    fun setDebugProPreview(enabled: Boolean)
    fun clearStatusMessage()
}

/**
 * Production Google Play Billing Library v8 (8.0.0) entitlement manager with
 * ON_RESUME reconciliation, pending-purchase safety, and offline/CI debug preview support.
 */
class PlayBillingEntitlementRepository(
    context: Context,
    private val prefsRepo: BenchPreferencesRepository,
) : EntitlementRepository, PurchasesUpdatedListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(EntitlementUiState())
    override val state: StateFlow<EntitlementUiState> = _state.asStateFlow()

    private val productDetailsCache = mutableMapOf<String, ProductDetails>()

    private val billingClient: BillingClient = BillingClient.newBuilder(context.applicationContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build(),
        )
        .enableAutoServiceReconnection()
        .build()

    init {
        scope.launch {
            prefsRepo.preferencesFlow.collect { prefs ->
                _state.update { current ->
                    val allowPreview = BuildConfig.DEBUG && prefs.debugProOverride
                    val effectiveTier = if (current.activePlayEntitlement || allowPreview) {
                        AppTier.PRO
                    } else {
                        AppTier.FREE
                    }
                    current.copy(
                        debugProOverride = allowPreview,
                        tier = effectiveTier,
                    )
                }
            }
        }
    }

    override fun initialize() {
        connectAndQuery()
    }

    override fun refreshEntitlements() {
        if (billingClient.isReady) {
            queryActivePurchases()
            queryCatalog()
        } else {
            connectAndQuery()
        }
    }

    override fun restorePurchases() {
        _state.update { it.copy(isLoading = true, statusMessage = null) }
        if (billingClient.isReady) {
            queryActivePurchases(userInitiatedRestore = true)
        } else {
            connectAndQuery(userInitiatedRestore = true)
        }
    }

    override fun setDebugProPreview(enabled: Boolean) {
        if (!BuildConfig.DEBUG) return
        _state.update { current ->
            val effectiveTier = if (current.activePlayEntitlement || enabled) AppTier.PRO else AppTier.FREE
            current.copy(
                debugProOverride = enabled,
                tier = effectiveTier,
                statusMessage = if (enabled) {
                    "Pro Preview enabled for offline verification."
                } else {
                    "Switched back to Free tier preview."
                },
            )
        }
        scope.launch {
            prefsRepo.setDebugProOverride(enabled)
        }
    }

    override fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    override fun launchPurchase(activity: Activity, productId: String) {
        val details = productDetailsCache[productId]
        if (!billingClient.isReady || details == null) {
            _state.update {
                it.copy(
                    statusMessage = "Google Play Store catalog unavailable on this device. " +
                        "Use Offline Pro Preview below for testing.",
                )
            }
            return
        }

        val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)

        if (details.productType == BillingClient.ProductType.SUBS) {
            val offerToken = details.subscriptionOfferDetails?.firstOrNull()?.offerToken
            if (offerToken.isNullOrBlank()) {
                _state.update { it.copy(statusMessage = "No active subscription offer found for $productId.") }
                return
            }
            productParamsBuilder.setOfferToken(offerToken)
        }

        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
            .build()

        val result = billingClient.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            _state.update { it.copy(statusMessage = "Play Billing launch returned: ${result.debugMessage}") }
        }
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, purchases: MutableList<Purchase>?) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                handlePurchaseList(purchases.orEmpty(), userInitiatedRestore = false)
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _state.update { it.copy(statusMessage = "Purchase canceled.") }
            }
            else -> {
                _state.update {
                    it.copy(
                        statusMessage = "Billing status (${billingResult.responseCode}): " +
                            billingResult.debugMessage,
                    )
                }
            }
        }
    }

    private fun connectAndQuery(userInitiatedRestore: Boolean = false) {
        billingClient.startConnection(
            object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        _state.update { it.copy(isBillingAvailable = true) }
                        queryCatalog()
                        queryActivePurchases(userInitiatedRestore)
                    } else {
                        _state.update {
                            it.copy(
                                isBillingAvailable = false,
                                isLoading = false,
                                statusMessage = if (userInitiatedRestore) {
                                    "Google Play Billing unavailable (${billingResult.responseCode})."
                                } else {
                                    it.statusMessage
                                },
                            )
                        }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _state.update { it.copy(isBillingAvailable = false, isLoading = false) }
                }
            },
        )
    }

    private fun queryCatalog() {
        val subsProducts = PlayBillingIds.subscriptionIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }
        val inAppProducts = PlayBillingIds.oneTimeIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.INAPP)
                .build()
        }

        queryProductType(subsProducts)
        queryProductType(inAppProducts)
    }

    private fun queryProductType(products: List<QueryProductDetailsParams.Product>) {
        if (products.isEmpty()) return
        val params = QueryProductDetailsParams.newBuilder().setProductList(products).build()
        billingClient.queryProductDetailsAsync(params) { billingResult, productDetailsResult ->
            if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                productDetailsResult.productDetailsList.forEach { details ->
                    productDetailsCache[details.productId] = details
                }
                rebuildPlansFromCache()
            }
        }
    }

    private fun rebuildPlansFromCache() {
        val defaults = EntitlementUiState.defaultFallbackPlans()
        val updated = defaults.map { fallback ->
            val details = productDetailsCache[fallback.productId] ?: return@map fallback
            val livePrice = if (details.productType == BillingClient.ProductType.SUBS) {
                details.subscriptionOfferDetails
                    ?.firstOrNull()
                    ?.pricingPhases
                    ?.pricingPhaseList
                    ?.firstOrNull()
                    ?.formattedPrice
            } else {
                details.oneTimePurchaseOfferDetails?.formattedPrice
            }
            fallback.copy(priceDisplay = livePrice ?: fallback.priceDisplay)
        }
        _state.update { it.copy(plans = updated) }
    }

    private fun queryActivePurchases(userInitiatedRestore: Boolean = false) {
        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        val inAppParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()

        billingClient.queryPurchasesAsync(subsParams) { subsRes, subsPurchases ->
            billingClient.queryPurchasesAsync(inAppParams) { inAppRes, inAppPurchases ->
                val allPurchases = mutableListOf<Purchase>()
                if (subsRes.responseCode == BillingClient.BillingResponseCode.OK) {
                    allPurchases.addAll(subsPurchases)
                }
                if (inAppRes.responseCode == BillingClient.BillingResponseCode.OK) {
                    allPurchases.addAll(inAppPurchases)
                }
                handlePurchaseList(allPurchases, userInitiatedRestore)
            }
        }
    }

    private fun handlePurchaseList(purchases: List<Purchase>, userInitiatedRestore: Boolean) {
        val ownedProIds = setOf(
            PlayBillingIds.PRO_MONTHLY,
            PlayBillingIds.PRO_YEARLY,
            PlayBillingIds.PRO_LIFETIME,
        )
        val matchingPurchases = purchases.filter { p -> p.products.any { it in ownedProIds } }
        var hasPurchased = false
        var hasPending = false

        for (purchase in matchingPurchases) {
            if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) {
                hasPurchased = true
                acknowledgeIfNeeded(purchase)
            } else if (purchase.purchaseState == Purchase.PurchaseState.PENDING) {
                hasPending = true
            }
        }

        _state.update { current ->
            val allowPreview = BuildConfig.DEBUG && current.debugProOverride
            val effectiveTier = if (hasPurchased || allowPreview) AppTier.PRO else AppTier.FREE
            current.copy(
                activePlayEntitlement = hasPurchased,
                hasPendingPurchase = hasPending,
                tier = effectiveTier,
                isLoading = false,
                statusMessage = resolveRestoreStatus(hasPending, userInitiatedRestore, hasPurchased)
                    ?: current.statusMessage,
            )
        }
    }

    private fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        val ackParams = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        billingClient.acknowledgePurchase(ackParams) { }
    }

    private fun resolveRestoreStatus(
        hasPending: Boolean,
        userInitiatedRestore: Boolean,
        hasPurchased: Boolean,
    ): String? = when {
        hasPending -> "Purchase is pending Play verification. Pro unlocks once payment settles."
        userInitiatedRestore && hasPurchased -> "ChronoBeat Pro entitlement restored."
        userInitiatedRestore -> "No active Play purchases found for this account."
        else -> null
    }
}
