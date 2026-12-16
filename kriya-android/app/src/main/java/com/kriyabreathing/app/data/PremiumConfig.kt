package com.kriyabreathing.app.data

/**
 * Premium visibility switch (v0.7.1, Manu's decision 2026-12-16:
 * "Hide Premium until Play products are ready, then bring it back").
 *
 * [ENABLED] is the single source of truth. While it is false:
 *  - every premium gate is open (techniques, talks, Learn stages,
 *    Hindi voice, unlimited Kriyaba questions),
 *  - no purchase surface renders anywhere (no paywall route, no
 *    Premium badges, no Restore, no upsell copy),
 *  - billing code stays compiled but inert (no Play connection).
 *
 * TO BRING PREMIUM BACK (one line): create the Play Console
 * products (premium_monthly, premium_yearly, founding_lifetime),
 * put the app on an internal test track with a licence tester,
 * flip [ENABLED] to true, rebuild. v0.7.0 behaviour returns
 * exactly: gates, caps, Premium screen and Restore.
 *
 * The pure functions take [enabled] as a parameter so both flag
 * states are unit-testable while the shipped constant stays false.
 */
object PremiumConfig {

    /** Flip to true only when Play products exist (see above). */
    const val ENABLED: Boolean = false

    /**
     * The premium state the app behaves with: while Premium is
     * hidden every gate is open, so this is true regardless of
     * entitlement; while enabled it is the real entitlement.
     */
    fun effectivePremium(
        enabled: Boolean = ENABLED,
        entitlementPremium: Boolean
    ): Boolean = !enabled || entitlementPremium

    /** True when purchase UI (paywall, badges, Restore) may render. */
    fun showPurchaseSurface(enabled: Boolean = ENABLED): Boolean = enabled

    /** Technique gate: locked only when enabled, non-free, unentitled. */
    fun isTechniqueLocked(
        enabled: Boolean = ENABLED,
        entitlementPremium: Boolean,
        techniqueId: String,
        freeIds: Set<String>
    ): Boolean = enabled && techniqueId !in freeIds && !entitlementPremium

    /** Talk gate: playable when free-shelf or effectively premium. */
    fun canPlayTalk(
        enabled: Boolean = ENABLED,
        entitlementPremium: Boolean,
        isFreeShelf: Boolean
    ): Boolean = isFreeShelf || effectivePremium(enabled, entitlementPremium)

    /**
     * Kriyaba daily-cap gate: while hidden the cap never applies
     * (unlimited questions); while enabled the free cap holds.
     */
    fun kriyabaCanAsk(
        enabled: Boolean = ENABLED,
        entitlementPremium: Boolean,
        storedDate: String,
        storedCount: Int,
        today: String
    ): Boolean = KriyabaFreeCap.canAsk(
        storedDate, storedCount, today,
        effectivePremium(enabled, entitlementPremium)
    )

    /** Learn-path premium node state applies only while enabled. */
    fun pathNodePaywalled(
        enabled: Boolean = ENABLED,
        entitlementPremium: Boolean,
        premiumGated: Boolean
    ): Boolean = enabled && premiumGated && !entitlementPremium
}
