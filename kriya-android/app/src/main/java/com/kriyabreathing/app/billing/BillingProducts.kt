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
         * Pre-launch / offline reference prices (INR, per Judge 3).
         * US anchors: annual $49.99, monthly $7.99, lifetime $99 — Play
         * localises from the INR base price at product setup.
         */
        val FALLBACKS: List<PaywallProduct> = listOf(
            PaywallProduct(
                productId = BillingProducts.PREMIUM_ANNUAL,
                kind = PlanKind.ANNUAL,
                title = "Annual",
                displayPrice = "₹1,999",
                displayPeriod = "/year",
                perDayNote = "₹5.5 a day — less than a chai",
                trialNote = "7 days free, then ₹1,999/year",
                isFromPlay = false
            ),
            PaywallProduct(
                productId = BillingProducts.PREMIUM_MONTHLY,
                kind = PlanKind.MONTHLY,
                title = "Monthly",
                displayPrice = "₹299",
                displayPeriod = "/month",
                isFromPlay = false
            ),
            PaywallProduct(
                productId = BillingProducts.FOUNDING_LIFETIME,
                kind = PlanKind.LIFETIME,
                title = "Founding Lifetime",
                displayPrice = "₹4,999",
                displayPeriod = "one-time",
                perDayNote = "One payment. Yours for life.",
                isFromPlay = false
            )
        )
    }
}
