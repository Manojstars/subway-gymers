package com.kriyabreathing.app.session

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Radiance mapping (v0.7.1): inhale gathers light at the heart,
 * exhale sends rays and motes outward beyond the medallion,
 * holds rest, reduced motion is one calm static radiance.
 */
class RadianceLogicTest {

    private fun breath(kind: BreathKind, fullness: Float, airflow: Float) =
        BreathMotionState(fullness = fullness, airflow = airflow, amplitude = 1f, kind = kind)

    @Test
    fun `exhale rays reach further out than inhale rays`() {
        val inhale = RadianceLogic.params(breath(BreathKind.INHALE, 0.8f, 0.6f), true, false)
        val exhale = RadianceLogic.params(breath(BreathKind.EXHALE, 0.2f, -0.6f), true, false)
        assertTrue(exhale.rayReach > inhale.rayReach)
        assertTrue("exhale rays pass the medallion edge", exhale.rayReach > 1.3f)
    }

    @Test
    fun `motes drift inward on inhale and outward on exhale`() {
        assertTrue(RadianceLogic.params(breath(BreathKind.INHALE, 0.5f, 0.5f), true, false).moteDrift < 0f)
        assertTrue(RadianceLogic.params(breath(BreathKind.EXHALE, 0.5f, -0.5f), true, false).moteDrift > 0f)
        assertEquals(0f, RadianceLogic.params(breath(BreathKind.HOLD_FULL, 1f, 0f), true, false).moteDrift)
    }

    @Test
    fun `heart glow gathers as the inhale fills`() {
        val early = RadianceLogic.params(breath(BreathKind.INHALE, 0.1f, 0.5f), true, false)
        val full = RadianceLogic.params(breath(BreathKind.INHALE, 0.95f, 0.5f), true, false)
        assertTrue(full.heartAlpha > early.heartAlpha)
        assertTrue(full.figureScale > early.figureScale)
    }

    @Test
    fun `reduced motion and still sessions get one calm static radiance`() {
        val reduced = RadianceLogic.params(breath(BreathKind.EXHALE, 0.2f, -0.6f), true, true)
        val still = RadianceLogic.params(breath(BreathKind.STILL, 0.15f, 0f), false, false)
        assertEquals(reduced, still)
        assertEquals(0f, reduced.moteDrift)
        assertEquals(1f, reduced.figureScale)
    }

    @Test
    fun `all parameters stay in range across the breath cycle`() {
        for (kind in BreathKind.entries) {
            for (f in listOf(0f, 0.25f, 0.5f, 0.75f, 1f)) {
                val p = RadianceLogic.params(breath(kind, f, 0f), true, false)
                assertTrue(p.haloAlpha in 0f..1f)
                assertTrue(p.rayAlpha in 0f..1f)
                assertTrue(p.heartAlpha in 0f..1f)
                assertTrue(p.rayReach >= 1f)
                assertTrue(p.figureScale in 1f..1.03f)
            }
        }
    }
}
