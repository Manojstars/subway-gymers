package com.kriyabreathing.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Premium visibility flag (v0.7.1, Manu 2026-12-16): while
 * [PremiumConfig.ENABLED] is false every gate is open and no
 * purchase surface may render; while true the v0.7.0 gates hold
 * exactly. Both states are tested through the parameterised
 * logic, plus the shipped constant's live behaviour.
 */
class PremiumConfigTest {

    private val freeIds = PremiumGate.freeIds

    // ------------------------------------------------ hidden state

    @Test
    fun `hidden premium opens every gate without entitlement`() {
        assertTrue(PremiumConfig.effectivePremium(enabled = false, entitlementPremium = false))
        assertTrue(PremiumConfig.effectivePremium(enabled = false, entitlementPremium = true))
        assertFalse(PremiumConfig.showPurchaseSurface(enabled = false))
    }

    @Test
    fun `hidden premium locks no technique`() {
        for (t in Techniques.guided) {
            assertFalse(
                "technique ${t.id} locked while hidden",
                PremiumConfig.isTechniqueLocked(
                    enabled = false, entitlementPremium = false,
                    techniqueId = t.id, freeIds = freeIds
                )
            )
        }
    }

    @Test
    fun `hidden premium plays every talk slot`() {
        for (index in KriyaTalks.all.indices) {
            assertTrue(
                PremiumConfig.canPlayTalk(
                    enabled = false, entitlementPremium = false,
                    isFreeShelf = KriyaTalks.isFree(index)
                )
            )
        }
    }

    @Test
    fun `hidden premium removes the Kriyaba daily cap`() {
        // Far beyond the free cap: still allowed while hidden.
        assertTrue(
            PremiumConfig.kriyabaCanAsk(
                enabled = false, entitlementPremium = false,
                storedDate = "2026-12-16", storedCount = 500, today = "2026-12-16"
            )
        )
    }

    @Test
    fun `hidden premium never paywalls a Learn path node`() {
        assertFalse(
            PremiumConfig.pathNodePaywalled(
                enabled = false, entitlementPremium = false, premiumGated = true
            )
        )
    }

    // ----------------------------------------------- enabled state

    @Test
    fun `enabled premium restores the v070 gates`() {
        assertFalse(PremiumConfig.effectivePremium(enabled = true, entitlementPremium = false))
        assertTrue(PremiumConfig.effectivePremium(enabled = true, entitlementPremium = true))
        assertTrue(PremiumConfig.showPurchaseSurface(enabled = true))
    }

    @Test
    fun `enabled premium locks non-free techniques without entitlement`() {
        assertFalse(
            PremiumConfig.isTechniqueLocked(
                enabled = true, entitlementPremium = false,
                techniqueId = "hong_sau", freeIds = freeIds
            )
        )
        assertTrue(
            PremiumConfig.isTechniqueLocked(
                enabled = true, entitlementPremium = false,
                techniqueId = "sat_kriya", freeIds = freeIds
            )
        )
        assertFalse(
            PremiumConfig.isTechniqueLocked(
                enabled = true, entitlementPremium = true,
                techniqueId = "sat_kriya", freeIds = freeIds
            )
        )
    }

    @Test
    fun `enabled premium keeps the talk free shelf and the Kriyaba cap`() {
        assertTrue(
            PremiumConfig.canPlayTalk(
                enabled = true, entitlementPremium = false, isFreeShelf = true
            )
        )
        assertFalse(
            PremiumConfig.canPlayTalk(
                enabled = true, entitlementPremium = false, isFreeShelf = false
            )
        )
        assertTrue(
            PremiumConfig.canPlayTalk(
                enabled = true, entitlementPremium = true, isFreeShelf = false
            )
        )
        assertFalse(
            PremiumConfig.kriyabaCanAsk(
                enabled = true, entitlementPremium = false,
                storedDate = "2026-12-16",
                storedCount = KriyabaConfig.FREE_DAILY_QUESTIONS,
                today = "2026-12-16"
            )
        )
        assertTrue(
            PremiumConfig.kriyabaCanAsk(
                enabled = true, entitlementPremium = true,
                storedDate = "2026-12-16", storedCount = 500, today = "2026-12-16"
            )
        )
    }

    @Test
    fun `enabled premium paywalls gated Learn nodes without entitlement`() {
        assertTrue(
            PremiumConfig.pathNodePaywalled(
                enabled = true, entitlementPremium = false, premiumGated = true
            )
        )
        assertFalse(
            PremiumConfig.pathNodePaywalled(
                enabled = true, entitlementPremium = true, premiumGated = true
            )
        )
        assertFalse(
            PremiumConfig.pathNodePaywalled(
                enabled = true, entitlementPremium = false, premiumGated = false
            )
        )
    }

    // ------------------------------------------- shipped constant

    @Test
    fun `shipped build hides premium and PremiumGate reads open`() {
        assertFalse(PremiumConfig.ENABLED)
        PremiumGate.premiumUnlocked = false // raw entitlement: none
        assertTrue(PremiumGate.premiumUnlocked)
        for (t in Techniques.guided) {
            assertFalse("technique ${t.id} locked in shipped build", PremiumGate.isLocked(t))
        }
    }
}
