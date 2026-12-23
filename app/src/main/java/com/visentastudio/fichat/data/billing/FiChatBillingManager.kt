package com.visentastudio.fichat.data.billing

import android.app.Activity
import android.content.Context
import android.util.Log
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
import com.visentastudio.fichat.data.local.preference.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SubscriptionPlan(
    val planId: String,
    val basePlanId: String,
    val durationMonths: Int,
    val fallbackPriceIdr: String,
    val fallbackPriceUsd: String,
    val savingsPercent: Int?
) {
    MONTHLY(
        planId = "fichat_pro_1m",
        basePlanId = "fichat-pro-1m",
        durationMonths = 1,
        fallbackPriceIdr = "Rp 29.000",
        fallbackPriceUsd = "$2.99",
        savingsPercent = null
    ),
    QUARTERLY(
        planId = "fichat_pro_3m",
        basePlanId = "fichat-pro-3m",
        durationMonths = 3,
        fallbackPriceIdr = "Rp 69.000",
        fallbackPriceUsd = "$6.99",
        savingsPercent = 20
    ),
    YEARLY(
        planId = "fichat_pro_1y",
        basePlanId = "fichat-pro-1y",
        durationMonths = 12,
        fallbackPriceIdr = "Rp 189.000",
        fallbackPriceUsd = "$18.99",
        savingsPercent = 45
    );

    companion object {
        const val SUBSCRIPTION_PRODUCT_ID = "fichat_pro"

        fun fromPlanId(id: String?): SubscriptionPlan? {
            if (id.isNullOrBlank()) return null
            return entries.firstOrNull {
                it.planId.equals(id, ignoreCase = true) ||
                    it.basePlanId.equals(id, ignoreCase = true)
            }
        }
    }
}

data class ResolvedPlanOffer(
    val plan: SubscriptionPlan,
    val productDetails: ProductDetails,
    val offerToken: String,
    val formattedPrice: String
)

data class BillingUiState(
    val isPremium: Boolean = false,
    val hasPaidSubscription: Boolean = false,
    val rewardedProExpiryMs: Long = 0L,
    val rewardedDailyUsed: Int = 0,
    val maxDailyRewards: Int = com.visentastudio.fichat.data.ads.FiChatRewardedAdManager.MAX_DAILY_REWARDS,
    val activePlanId: String? = null,
    val isStoreConnected: Boolean = false,
    val isLoadingProducts: Boolean = false,
    val isProcessingPurchase: Boolean = false,
    val resolvedOffers: Map<SubscriptionPlan, ResolvedPlanOffer> = emptyMap(),
    val statusMessage: String? = null,
    val isStatusError: Boolean = false
) {
    val isRewardedPassActive: Boolean
        get() = rewardedProExpiryMs > System.currentTimeMillis()

    val remainingDailyRewards: Int
        get() = (maxDailyRewards - rewardedDailyUsed).coerceAtLeast(0)

    val canWatchRewardedAd: Boolean
        get() = !hasPaidSubscription && remainingDailyRewards > 0
}

class FiChatBillingManager(
    context: Context,
    private val preferencesRepository: UserPreferencesRepository
) : PurchasesUpdatedListener {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _uiState = MutableStateFlow(BillingUiState())
    val uiState: StateFlow<BillingUiState> = _uiState.asStateFlow()

    @Volatile
    private var lastRequestedPlanId: String? = null

    private val billingClient: BillingClient = BillingClient.newBuilder(appContext)
        .setListener(this)
        .enablePendingPurchases(
            PendingPurchasesParams.newBuilder()
                .enableOneTimeProducts()
                .enablePrepaidPlans()
                .build()
        )
        .enableAutoServiceReconnection()
        .build()

    init {
        scope.launch {
            preferencesRepository.isPremiumFlow.collect { premium ->
                _uiState.update { it.copy(isPremium = premium) }
            }
        }
        scope.launch {
            preferencesRepository.hasPaidSubscriptionFlow.collect { paid ->
                _uiState.update { it.copy(hasPaidSubscription = paid) }
            }
        }
        scope.launch {
            preferencesRepository.rewardedProExpiryMsFlow.collect { expiryMs ->
                _uiState.update { state ->
                    state.copy(
                        rewardedProExpiryMs = expiryMs,
                        isPremium = state.hasPaidSubscription || expiryMs > System.currentTimeMillis()
                    )
                }
            }
        }
        scope.launch {
            preferencesRepository.rewardedDailyUsedFlow.collect { used ->
                _uiState.update { it.copy(rewardedDailyUsed = used) }
            }
        }
        scope.launch {
            preferencesRepository.premiumPlanIdFlow.collect { planId ->
                _uiState.update { it.copy(activePlanId = planId) }
            }
        }
        connectAndSync()
    }

    fun grantRewardedProPass(durationMs: Long) {
        scope.launch {
            preferencesRepository.grantRewardedProPass(durationMs)
        }
    }

    fun connectAndSync() {
        if (billingClient.isReady) {
            querySubscriptionProducts()
            queryActivePurchases(userInitiated = false)
            return
        }
        _uiState.update { it.copy(isLoadingProducts = true) }
        try {
            billingClient.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(billingResult: BillingResult) {
                    if (billingResult.responseCode == BillingClient.BillingResponseCode.OK) {
                        _uiState.update { it.copy(isStoreConnected = true) }
                        querySubscriptionProducts()
                        queryActivePurchases(userInitiated = false)
                    } else {
                        Log.w(TAG, "Billing setup failed: ${billingResult.responseCode} ${billingResult.debugMessage}")
                        _uiState.update {
                            it.copy(
                                isStoreConnected = false,
                                isLoadingProducts = false
                            )
                        }
                    }
                }

                override fun onBillingServiceDisconnected() {
                    _uiState.update { it.copy(isStoreConnected = false, isLoadingProducts = false) }
                }
            })
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start Play Billing connection", e)
            _uiState.update { it.copy(isStoreConnected = false, isLoadingProducts = false) }
        }
    }

    fun querySubscriptionProducts() {
        if (!billingClient.isReady) return
        _uiState.update { it.copy(isLoadingProducts = true) }

        val productIds = listOf(
            SubscriptionPlan.SUBSCRIPTION_PRODUCT_ID,
            SubscriptionPlan.MONTHLY.planId,
            SubscriptionPlan.QUARTERLY.planId,
            SubscriptionPlan.YEARLY.planId
        )

        val products = productIds.map { id ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(id)
                .setProductType(BillingClient.ProductType.SUBS)
                .build()
        }

        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(products)
            .build()

        billingClient.queryProductDetailsAsync(params) { billingResult, queryProductDetailsResult ->
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                Log.w(TAG, "queryProductDetails failed: ${billingResult.responseCode} ${billingResult.debugMessage}")
                _uiState.update { it.copy(isLoadingProducts = false) }
                return@queryProductDetailsAsync
            }

            val resolved = mutableMapOf<SubscriptionPlan, ResolvedPlanOffer>()
            val detailsList = queryProductDetailsResult.productDetailsList
            for (details in detailsList) {
                val offers = details.subscriptionOfferDetails.orEmpty()
                if (details.productId == SubscriptionPlan.SUBSCRIPTION_PRODUCT_ID) {
                    for (plan in SubscriptionPlan.entries) {
                        val matchingOffer = offers.firstOrNull { offer ->
                            offer.basePlanId.equals(plan.basePlanId, ignoreCase = true) ||
                                offer.basePlanId.equals(plan.planId, ignoreCase = true)
                        } ?: continue
                        val price = matchingOffer.pricingPhases.pricingPhaseList.lastOrNull()?.formattedPrice ?: continue
                        resolved[plan] = ResolvedPlanOffer(
                            plan = plan,
                            productDetails = details,
                            offerToken = matchingOffer.offerToken,
                            formattedPrice = price
                        )
                    }
                } else {
                    val matchedPlan = SubscriptionPlan.fromPlanId(details.productId) ?: continue
                    if (!resolved.containsKey(matchedPlan)) {
                        val firstOffer = offers.firstOrNull() ?: continue
                        val price = firstOffer.pricingPhases.pricingPhaseList.lastOrNull()?.formattedPrice ?: continue
                        resolved[matchedPlan] = ResolvedPlanOffer(
                            plan = matchedPlan,
                            productDetails = details,
                            offerToken = firstOffer.offerToken,
                            formattedPrice = price
                        )
                    }
                }
            }

            _uiState.update {
                it.copy(
                    isLoadingProducts = false,
                    resolvedOffers = resolved
                )
            }
        }
    }

    fun launchSubscriptionFlow(
        activity: Activity,
        plan: SubscriptionPlan,
        notConfiguredMessage: String
    ) {
        clearStatusMessage()
        val offer = _uiState.value.resolvedOffers[plan]
        if (!billingClient.isReady || offer == null) {
            if (!billingClient.isReady) {
                connectAndSync()
            } else {
                querySubscriptionProducts()
            }
            _uiState.update {
                it.copy(
                    statusMessage = notConfiguredMessage,
                    isStatusError = true
                )
            }
            return
        }

        lastRequestedPlanId = plan.planId
        _uiState.update { it.copy(isProcessingPurchase = true) }

        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(offer.productDetails)
            .setOfferToken(offer.offerToken)
            .build()

        val billingFlowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()

        val result = billingClient.launchBillingFlow(activity, billingFlowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            Log.w(TAG, "launchBillingFlow returned ${result.responseCode}: ${result.debugMessage}")
            _uiState.update {
                it.copy(
                    isProcessingPurchase = false,
                    statusMessage = result.debugMessage.ifBlank { notConfiguredMessage },
                    isStatusError = true
                )
            }
        }
    }

    fun restorePurchases(
        restoredMessage: String,
        noActiveMessage: String
    ) {
        clearStatusMessage()
        if (!billingClient.isReady) {
            connectAndSync()
            _uiState.update {
                it.copy(
                    statusMessage = noActiveMessage,
                    isStatusError = false
                )
            }
            return
        }
        queryActivePurchases(
            userInitiated = true,
            restoredMessage = restoredMessage,
            noActiveMessage = noActiveMessage
        )
    }

    private fun queryActivePurchases(
        userInitiated: Boolean,
        restoredMessage: String? = null,
        noActiveMessage: String? = null
    ) {
        if (!billingClient.isReady) return
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()

        billingClient.queryPurchasesAsync(params) { billingResult, purchases ->
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                if (userInitiated && noActiveMessage != null) {
                    _uiState.update { it.copy(statusMessage = noActiveMessage, isStatusError = false) }
                }
                return@queryPurchasesAsync
            }

            val validSubscription = purchases.firstOrNull { purchase ->
                purchase.purchaseState == Purchase.PurchaseState.PURCHASED &&
                    purchase.products.any { productId ->
                        productId == SubscriptionPlan.SUBSCRIPTION_PRODUCT_ID ||
                            SubscriptionPlan.fromPlanId(productId) != null
                    }
            }

            if (validSubscription != null) {
                acknowledgeIfNeeded(validSubscription)
                val resolvedPlanId = resolvePlanIdFromPurchase(validSubscription)
                scope.launch {
                    preferencesRepository.setPremiumPlan(true, resolvedPlanId)
                }
                if (userInitiated && restoredMessage != null) {
                    _uiState.update { it.copy(statusMessage = restoredMessage, isStatusError = false) }
                }
            } else {
                // Only revoke entitlement when Play Billing explicitly confirms zero active subscriptions
                if (_uiState.value.isStoreConnected) {
                    scope.launch {
                        preferencesRepository.setPremiumPlan(false, null)
                    }
                }
                if (userInitiated && noActiveMessage != null) {
                    _uiState.update { it.copy(statusMessage = noActiveMessage, isStatusError = false) }
                }
            }
        }
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?
    ) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val purchasedList = purchases.orEmpty()
                val valid = purchasedList.firstOrNull { it.purchaseState == Purchase.PurchaseState.PURCHASED }
                val pending = purchasedList.firstOrNull { it.purchaseState == Purchase.PurchaseState.PENDING }
                when {
                    valid != null -> {
                        acknowledgeIfNeeded(valid)
                        val planId = resolvePlanIdFromPurchase(valid)
                        scope.launch {
                            preferencesRepository.setPremiumPlan(true, planId)
                        }
                        _uiState.update {
                            it.copy(
                                isProcessingPurchase = false,
                                statusMessage = null,
                                isStatusError = false
                            )
                        }
                    }
                    pending != null -> {
                        _uiState.update {
                            it.copy(
                                isProcessingPurchase = false,
                                statusMessage = "Pembayaran sedang diproses Google Play. Akses Pro aktif otomatis setelah selesai.",
                                isStatusError = false
                            )
                        }
                    }
                    else -> {
                        _uiState.update { it.copy(isProcessingPurchase = false) }
                    }
                }
            }

            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _uiState.update { it.copy(isProcessingPurchase = false) }
            }

            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                _uiState.update { it.copy(isProcessingPurchase = false) }
                queryActivePurchases(userInitiated = false)
            }

            else -> {
                Log.w(TAG, "onPurchasesUpdated error: ${billingResult.responseCode} ${billingResult.debugMessage}")
                _uiState.update {
                    it.copy(
                        isProcessingPurchase = false,
                        statusMessage = billingResult.debugMessage.ifBlank { "Transaksi Google Play gagal (${billingResult.responseCode})." },
                        isStatusError = true
                    )
                }
            }
        }
    }

    private fun acknowledgeIfNeeded(purchase: Purchase) {
        if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED && !purchase.isAcknowledged) {
            val params = AcknowledgePurchaseParams.newBuilder()
                .setPurchaseToken(purchase.purchaseToken)
                .build()
            billingClient.acknowledgePurchase(params) { result ->
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    Log.w(TAG, "acknowledgePurchase failed: ${result.responseCode} ${result.debugMessage}")
                }
            }
        }
    }

    private fun resolvePlanIdFromPurchase(purchase: Purchase): String {
        val directMatch = purchase.products.firstOrNull { SubscriptionPlan.fromPlanId(it) != null }
        return directMatch ?: lastRequestedPlanId ?: _uiState.value.activePlanId ?: SubscriptionPlan.MONTHLY.planId
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null, isStatusError = false) }
    }

    fun release() {
        try {
            if (billingClient.isReady) {
                billingClient.endConnection()
            }
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val TAG = "FiChatBillingManager"
    }
}
