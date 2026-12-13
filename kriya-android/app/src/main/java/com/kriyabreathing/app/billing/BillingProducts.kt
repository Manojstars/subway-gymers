package com.kriyabreathing.app.billing

/**
 * Play product catalogue for Kriya Breathing Premium (v0.2.0).
 *
 * Product IDs are exact Play Console IDs — see launch/RELEASE-CHECKLIST.md
 * for the setup table (base plans, prices, trial offer). Changing an ID
 * here without creating it in Play Console puts the paywall into its
 * honest pre-launch [BillingState.Unavailable] state.
 */
object BillingProducts {
    const val PREMIUM_ANNUAL = "premium_annual"
    const val PREMIUM_MONTHLY = "premium_monthly"
    const val FOUNDING_LIFETIME = "founding_lifetime"

    /** Later (Judge 3 ranked items 6–7) — declared so IDs stay reserved. */
    const val PATRON_MONTHLY = "patron_monthly"
    const val GIFT_ANNUAL = "gift_annual"

    val SUBSCRIPTION_IDS: List<String> = listOf(PREMIUM_ANNUAL, PREMIUM_MONTHLY)
    val ONE_TIME_IDS: List<String> = listOf(FOUNDING_LIFETIME)
    val ALL_PREMIUM_IDS: Set<String> = (SUBSCRIPTION_IDS + ONE_TIME_IDS).toSet()

    /** Non-consumables are acknowledged, never consumed. */
    val NON_CONSUMABLE_IDS: Set<String> = setOf(FOUNDING_LIFETIME)

    /**
     * Founding Lifetime cap. Play Console has no hard sales cap for a
     * one-time product: the cap is enforced by deactivating the product
     * after 500 sales or 90 days (see RELEASE-CHECKLIST.md), or later by
     * the cotax entitlement counter. Copy must stay honest about this.
     */
    const val FOUNDING_CAP = 500
}

enum class PlanKind { ANNUAL, MONTHLY, LIFETIME }

/**
 * UI-ready product model. [displayPrice] is the Play-formatted local price
 * when [isFromPlay] is true; otherwise it is a reference fallback price
 * and the paywall must show the "final price shown by Google Play" note.
 * The raw ProductDetails/offer token stay inside [BillingManager].
 */
data class PaywallProduct(
    val productId: String,
    val kind: PlanKind,
    val title: String,
    val displayPrice: String,
    val displayPeriod: String,
    val perDayNote: String? = null,
    val trialNote: String? = null,
    val isFromPlay: Boolean = false
) {
    companion object {
        /**
         * Display metadata keyed by product id. Prices, periods and
         * trial terms always come from Google Play ProductDetails —
         * the app never hardcodes a price a user could be charged.
         */
        fun titleFor(productId: String): String = when (productId) {
            BillingProducts.PREMIUM_ANNUAL -> "Annual"
            BillingProducts.PREMIUM_MONTHLY -> "Monthly"
            BillingProducts.FOUNDING_LIFETIME -> "Founding Lifetime"
            else -> "Premium"
        }

        fun periodFor(productId: String): String = when (productId) {
            BillingProducts.PREMIUM_ANNUAL -> "/year"
            BillingProducts.PREMIUM_MONTHLY -> "/month"
            BillingProducts.FOUNDING_LIFETIME -> "one-time"
            else -> ""
        }

        fun perDayNoteFor(productId: String): String? = when (productId) {
            BillingProducts.FOUNDING_LIFETIME -> "One payment. Yours for life."
            else -> null
        }
    }
}
