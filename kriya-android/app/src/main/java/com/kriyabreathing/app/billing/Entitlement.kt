package com.kriyabreathing.app.billing

/**
 * Entitlement model for Kriya Breathing Premium.
 *
 * Two sources of truth, in priority order:
 *  1. A signed server token from the cotax entitlement mirror
 *     (valid ≤ 72h, see [EntitlementConfig]) — the only source that can
 *     report GRACE_PERIOD / ACCOUNT_HOLD / PAUSED, which Play Billing's
 *     on-device API does not expose.
 *  2. On-device Play purchases (queryPurchasesAsync) — sufficient for
 *     ACTIVE / CANCELLED_ACTIVE / PENDING_PAYMENT / FREE.
 *
 * Until the cotax mirror is switched on, the app runs in local-trust
 * mode: Play purchases on this device decide entitlement, cached in
 * [EntitlementCache] so Premium survives process death and offline use.
 */
enum class EntitlementStatus {
    /** No premium purchase. The full free sadhana applies. */
    FREE,

    /** Subscription active and auto-renewing, or lifetime owned. */
    ACTIVE,

    /** Cancelled in Play but paid period still running. Still Premium. */
    CANCELLED_ACTIVE,

    /** Payment failed; Play grace period running. Still Premium — prompt to fix payment. */
    GRACE_PERIOD,

    /** Grace expired; Play account hold. Not Premium until payment is fixed. */
    ACCOUNT_HOLD,

    /** Subscription paused by the user in Play. Not Premium until it resumes. */
    PAUSED,

    /** Purchase created, payment not yet completed (e.g. pending cash/UPI flow). Not Premium yet. */
    PENDING_PAYMENT,

    /** Subscription ended. Free tier applies. */
    EXPIRED
}

enum class EntitlementSource { PLAY_LOCAL, SERVER_TOKEN, CACHE, NONE }

data class Entitlement(
    val isPremium: Boolean,
    val status: EntitlementStatus,
    val productId: String? = null,
    val source: EntitlementSource = EntitlementSource.NONE,
    /** Server-token expiry (epoch millis) when known; null in local mode. */
    val expiresAtMillis: Long? = null,
    val autoRenewing: Boolean = false,
    val updatedAtMillis: Long = 0L
) {
    /** True when the user should see a "fix your payment" prompt (grace/hold). */
    val needsPaymentFix: Boolean
        get() = status == EntitlementStatus.GRACE_PERIOD ||
            status == EntitlementStatus.ACCOUNT_HOLD

    companion object {
        val FREE = Entitlement(
            isPremium = false,
            status = EntitlementStatus.FREE,
            source = EntitlementSource.NONE
        )
    }
}

/** Paywall-facing billing state. Every state has honest user copy in the UI. */
sealed interface BillingState {

    /** Connecting to Play / fetching products. */
    data object Loading : BillingState

    /**
     * Products fetched from Play (prices are always Play-real).
     * [notice] carries one-shot messages such as restore results.
     */
    data class Ready(
        val products: List<PaywallProduct>,
        val entitlement: Entitlement,
        val notice: String? = null
    ) : BillingState

    /**
     * Billing cannot sell anything right now: Play returned no
     * products, Play Billing is unavailable on the device, or the
     * build was not distributed through Play. The UI shows an honest
     * transient state with a retry; the free app stays fully usable.
     */
    data class Unavailable(val reason: String) : BillingState

    /** A recoverable failure (network, service disconnect). Offer retry. */
    data class Error(val message: String, val retryable: Boolean = true) : BillingState

    /** Play purchase sheet is open / result in flight. */
    data class Purchasing(val productId: String) : BillingState

    /** Payment pending completion outside the sheet (deferred payment methods). */
    data class Pending(val productId: String?) : BillingState

    /** Purchase completed and entitlement granted. */
    data class Success(val entitlement: Entitlement) : BillingState
}
