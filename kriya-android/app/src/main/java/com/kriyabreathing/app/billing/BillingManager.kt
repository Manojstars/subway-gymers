package com.kriyabreathing.app.billing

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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Play Billing 7 integration for Kriya Breathing Premium.
 *
 * Lifecycle: create once per process (parent wires it in MainActivity
 * or an Application class), call [start] on launch, [endConnection]
 * when the owning component is destroyed. Safe to call [start] again
 * after [endConnection] — a fresh BillingClient is built each time.
 *
 * Behaviour notes:
 *  - Products are queried for premium_annual / premium_monthly (SUBS)
 *    and founding_lifetime (INAPP). Prices always come from Play.
 *    Zero fetched products = [BillingState.Unavailable] with a retry —
 *    never a fake storefront and never hardcoded prices.
 *  - Purchases are acknowledged promptly (Play auto-refunds
 *    unacknowledged purchases after 3 days). The Founding Lifetime is
 *    a non-consumable: acknowledged, NEVER consumed.
 *  - [restorePurchases] re-queries Play (the v1 identity is the Play
 *    account, so entitlement survives reinstall) and re-acknowledges
 *    anything missed. It also runs automatically on every [start].
 *  - Reconnection is manual with capped backoff (Billing 7.x has no
 *    auto-reconnection builder flag; that arrived in Billing 8).
 *
 * Written against Play Billing 7.1.1 (see launch/BILLING-INTEGRATION.md
 * for the exact dependency line the parent adds).
 */
class BillingManager(context: Context) : PurchasesUpdatedListener, BillingClientStateListener {

    private val appContext: Context = context.applicationContext
    val entitlementManager: EntitlementManager = EntitlementManager(appContext)

    private var scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var billingClient: BillingClient? = null
    private var reconnectAttempts = 0

    /** Play product details + chosen offer token, keyed by product id. */
    private val productDetailsById = mutableMapOf<String, ProductDetails>()
    private val offerTokenById = mutableMapOf<String, String?>()

    private val _state = MutableStateFlow<BillingState>(BillingState.Loading)
    val state: StateFlow<BillingState> = _state.asStateFlow()

    val entitlement: StateFlow<Entitlement> = entitlementManager.entitlement

    // ------------------------------------------------------------- setup

    fun start() {
        if (billingClient?.isReady == true) {
            queryProducts()
            queryPurchases(restoreNotice = null)
            return
        }
        _state.value = BillingState.Loading
        if (!scope.isActive) {
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        }
        entitlementManager.restoreCachedServerToken()
        billingClient?.endConnection()
        billingClient = BillingClient.newBuilder(appContext)
            .setListener(this)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .build()
            )
            .build()
        billingClient?.startConnection(this)
    }

    fun retry() {
        reconnectAttempts = 0
        start()
    }

    fun endConnection() {
        billingClient?.endConnection()
        billingClient = null
        scope.cancel()
    }

    override fun onBillingSetupFinished(billingResult: BillingResult) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                reconnectAttempts = 0
                queryProducts()
                queryPurchases(restoreNotice = null)
            }
            BillingClient.BillingResponseCode.BILLING_UNAVAILABLE ->
                _state.value = BillingState.Unavailable(
                    "Play Billing is not available on this device, so Premium " +
                        "plans cannot be shown here. Your free sitting is unaffected."
                )
            BillingClient.BillingResponseCode.SERVICE_DISCONNECTED,
            BillingClient.BillingResponseCode.SERVICE_UNAVAILABLE,
            BillingClient.BillingResponseCode.NETWORK_ERROR ->
                scheduleReconnect()
            else -> _state.value = BillingState.Error(
                "Google Play could not be reached (${billingResult.responseCode}).",
                retryable = true
            )
        }
    }

    override fun onBillingServiceDisconnected() {
        scheduleReconnect()
    }

    private fun scheduleReconnect() {
        if (reconnectAttempts >= MAX_RECONNECT_ATTEMPTS) {
            _state.value = BillingState.Error(
                "Connection to Google Play was lost. Check your connection and try again.",
                retryable = true
            )
            return
        }
        reconnectAttempts++
        scope.launch {
            delay(RECONNECT_BASE_DELAY_MS * reconnectAttempts)
            billingClient?.startConnection(this@BillingManager)
        }
    }

    // ---------------------------------------------------------- products

    private fun queryProducts() {
        val client = billingClient ?: return
        val productList = buildList {
            BillingProducts.SUBSCRIPTION_IDS.forEach { id ->
                add(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(id)
                        .setProductType(BillingClient.ProductType.SUBS)
                        .build()
                )
            }
            BillingProducts.ONE_TIME_IDS.forEach { id ->
                add(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(id)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build()
                )
            }
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()
        // Billing 7.1.1 signature: (BillingResult, List<ProductDetails>).
        client.queryProductDetailsAsync(params) { billingResult: BillingResult, result: List<ProductDetails> ->
            if (billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
                _state.value = BillingState.Error(
                    "Premium plans could not be loaded. Please try again.",
                    retryable = true
                )
                return@queryProductDetailsAsync
            }
            val detailsList = result
            productDetailsById.clear()
            offerTokenById.clear()
            detailsList.forEach { details ->
                productDetailsById[details.productId] = details
                offerTokenById[details.productId] = chooseOfferToken(details)
            }
            if (detailsList.isEmpty()) {
                // Setup succeeded but Play returned no products (offline
                // catalogue, inactive products, or a Play-side hiccup).
                // Honest transient state with retry; the free app is
                // fully usable meanwhile.
                _state.value = BillingState.Unavailable(
                    EntitlementConfig.UNAVAILABLE_COPY +
                        " from Google Play just now. Check your connection " +
                        "and try again — your free sitting is unaffected."
                )
                return@queryProductDetailsAsync
            }
            publishReady(notice = null)
        }
    }

    /**
     * Picks the subscription offer to sell. For the annual plan the
     * free-trial offer (a zero-price introductory phase) wins; for
     * everything else the first offer (base plan) is used. One-time
     * products have no offer token.
     */
    private fun chooseOfferToken(details: ProductDetails): String? {
        val offers = details.subscriptionOfferDetails ?: return null
        if (offers.isEmpty()) return null
        if (details.productId == BillingProducts.PREMIUM_ANNUAL) {
            val trialOffer = offers.firstOrNull { offer ->
                offer.pricingPhases.pricingPhaseList.any { phase ->
                    phase.priceAmountMicros == 0L
                }
            }
            if (trialOffer != null) return trialOffer.offerToken
        }
        return offers.first().offerToken
    }

    private fun toPaywallProduct(details: ProductDetails): PaywallProduct {
        val kind = when (details.productId) {
            BillingProducts.PREMIUM_ANNUAL -> PlanKind.ANNUAL
            BillingProducts.PREMIUM_MONTHLY -> PlanKind.MONTHLY
            else -> PlanKind.LIFETIME
        }
        val offer = details.subscriptionOfferDetails
            ?.firstOrNull { it.offerToken == offerTokenById[details.productId] }
            ?: details.subscriptionOfferDetails?.firstOrNull()
        val phases = offer?.pricingPhases?.pricingPhaseList.orEmpty()
        val recurringPhase = phases.lastOrNull { it.priceAmountMicros > 0L }
        val trialPhase = phases.firstOrNull { it.priceAmountMicros == 0L }
        val oneTimePrice = details.oneTimePurchaseOfferDetails?.formattedPrice
        return PaywallProduct(
            productId = details.productId,
            kind = kind,
            title = PaywallProduct.titleFor(details.productId),
            displayPrice = recurringPhase?.formattedPrice ?: oneTimePrice ?: "",
            displayPeriod = PaywallProduct.periodFor(details.productId),
            perDayNote = PaywallProduct.perDayNoteFor(details.productId),
            trialNote = when {
                trialPhase != null && recurringPhase != null ->
                    "${trialDays(trialPhase.billingPeriod)} days free for new " +
                        "subscribers, then ${recurringPhase.formattedPrice}/year. " +
                        "Google Play confirms trial eligibility before you pay."
                else -> null
            },
            isFromPlay = true
        )
    }

    /** "P7D" -> 7. Falls back to 7 (our configured trial) if unparseable. */
    private fun trialDays(billingPeriod: String): Int {
        val match = Regex("""P(\d+)D""").find(billingPeriod)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 7
    }

    private fun publishReady(notice: String?) {
        val products = BillingProducts.ALL_PREMIUM_IDS.mapNotNull { id ->
            productDetailsById[id]?.let { toPaywallProduct(it) }
        }
        if (products.isEmpty()) {
            _state.value = BillingState.Unavailable(
                EntitlementConfig.UNAVAILABLE_COPY +
                    " from Google Play just now. Check your connection " +
                    "and try again — your free sitting is unaffected."
            )
            return
        }
        // Keep the canonical order: annual hero, monthly anchor, lifetime.
        val ordered = listOf(
            BillingProducts.PREMIUM_ANNUAL,
            BillingProducts.PREMIUM_MONTHLY,
            BillingProducts.FOUNDING_LIFETIME
        ).mapNotNull { id -> products.firstOrNull { it.productId == id } }
        _state.value = BillingState.Ready(
            products = ordered.ifEmpty { products },
            entitlement = entitlementManager.entitlement.value,
            notice = notice
        )
    }

    // ---------------------------------------------------------- purchase

    /**
     * Opens the Play purchase sheet for [productId]. Must be called
     * with a foreground [Activity]. No-ops into [BillingState.Error]
     * when the product was never fetched — the UI must never fake a
     * purchase the store did not complete.
     */
    fun launchPurchase(activity: Activity, productId: String) {
        val client = billingClient
        val details = productDetailsById[productId]
        if (client == null || !client.isReady || details == null) {
            _state.value = BillingState.Error(
                "This plan is not available yet. Please try again in a moment.",
                retryable = true
            )
            return
        }
        val productDetailsParams = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)
            .apply {
                offerTokenById[productId]?.let { setOfferToken(it) }
            }
            .build()
        val flowParams = BillingFlowParams.newBuilder()
            .setProductDetailsParamsList(listOf(productDetailsParams))
            .build()
        _state.value = BillingState.Purchasing(productId)
        val result = client.launchBillingFlow(activity, flowParams)
        if (result.responseCode != BillingClient.BillingResponseCode.OK) {
            when (result.responseCode) {
                BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED ->
                    restorePurchases()
                BillingClient.BillingResponseCode.USER_CANCELED ->
                    publishReady(notice = null)
                else -> _state.value = BillingState.Error(
                    "The purchase could not be started (${result.responseCode}).",
                    retryable = true
                )
            }
        }
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?
    ) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                val list = purchases.orEmpty()
                list.forEach { handlePurchase(it) }
                val hasPurchased = list.any {
                    it.purchaseState == Purchase.PurchaseState.PURCHASED
                }
                val hasPending = list.any {
                    it.purchaseState == Purchase.PurchaseState.PENDING
                }
                when {
                    hasPurchased -> {
                        entitlementManager.refreshFromPurchases(list)
                        _state.value = BillingState.Success(
                            entitlementManager.entitlement.value
                        )
                    }
                    hasPending -> {
                        entitlementManager.refreshFromPurchases(list)
                        _state.value = BillingState.Pending(
                            list.firstOrNull()?.products?.firstOrNull()
                        )
                    }
                    else -> publishReady(notice = null)
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED ->
                publishReady(notice = null)
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED ->
                restorePurchases()
            BillingClient.BillingResponseCode.SERVICE_DISCONNECTED,
            BillingClient.BillingResponseCode.NETWORK_ERROR -> {
                _state.value = BillingState.Error(
                    "The connection dropped during purchase. " +
                        "Use Restore Purchases — if Play completed the payment, Premium will unlock.",
                    retryable = true
                )
                scheduleReconnect()
            }
            else -> _state.value = BillingState.Error(
                "The purchase did not complete (${billingResult.responseCode}). " +
                    "No charge was made by this app; check Play for the final status.",
                retryable = true
            )
        }
    }

    /**
     * Acknowledges a completed purchase. Subscriptions and the
     * Founding Lifetime (non-consumable) are acknowledged only —
     * consuming the lifetime would erase ownership, so it is never
     * consumed. A future consumable (e.g. a gift credit) would be
     * consumed here after entitlement is granted.
     */
    private fun handlePurchase(purchase: Purchase) {
        if (purchase.purchaseState != Purchase.PurchaseState.PURCHASED) return
        if (purchase.isAcknowledged) return
        val client = billingClient ?: return
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        client.acknowledgePurchase(params) { result ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                // Acknowledgement is retried on the next queryPurchases
                // (every start/restore re-runs handlePurchase). Play
                // allows 3 days before auto-refunding, so a transient
                // failure here must not block the user's Premium.
            }
        }
    }

    // ----------------------------------------------------------- restore

    /** Re-queries Play for owned purchases and re-derives entitlement. */
    fun restorePurchases() {
        if (billingClient?.isReady != true) {
            _state.value = BillingState.Error(
                "Google Play is not connected yet. Please try again.",
                retryable = true
            )
            retry()
            return
        }
        queryPurchases(restoreNotice = RESTORE_NOTICE_MARKER)
    }

    private fun queryPurchases(restoreNotice: String?) {
        val client = billingClient ?: return
        val collected = mutableListOf<Purchase>()
        var remaining = 2
        fun onDone() {
            remaining--
            if (remaining > 0) return
            collected.forEach { handlePurchase(it) }
            entitlementManager.refreshFromPurchases(collected)
            val entitlement = entitlementManager.entitlement.value
            val notice = when {
                restoreNotice == null -> null
                entitlement.isPremium -> "Purchases restored — Premium is active."
                else -> "No Premium purchases were found on this Google Play account."
            }
            if (_state.value is BillingState.Purchasing ||
                _state.value is BillingState.Success
            ) {
                // Do not stomp an in-flight purchase result.
                return
            }
            if (productDetailsById.isNotEmpty()) {
                publishReady(notice = notice)
            } else if (entitlement.isPremium) {
                _state.value = BillingState.Success(entitlement)
            }
        }
        val subsParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.SUBS)
            .build()
        val inappParams = QueryPurchasesParams.newBuilder()
            .setProductType(BillingClient.ProductType.INAPP)
            .build()
        client.queryPurchasesAsync(subsParams) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                collected += purchases
            }
            onDone()
        }
        client.queryPurchasesAsync(inappParams) { result, purchases ->
            if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                collected += purchases
            }
            onDone()
        }
    }

    private companion object {
        const val MAX_RECONNECT_ATTEMPTS = 3
        const val RECONNECT_BASE_DELAY_MS = 1_000L
        const val RESTORE_NOTICE_MARKER = "restore"
    }
}
