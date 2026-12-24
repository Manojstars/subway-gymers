package com.kriyabreathing.app.session

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * World-chanting mapping (v0.9.0): the environment and chant
 * swell on the inhale, soften on the exhale, freeze through
 * holds (subtle glow only), and rest static under reduced
 * motion. Ambience gain is gentle, ducked and mute-absolute.
 */
class WorldChantingTest {

    private fun breath(kind: BreathKind, fullness: Float, airflow: Float, amp: Float = 1f) =
        BreathMotionState(fullness = fullness, airflow = airflow, amplitude = amp, kind = kind)

    @Test
    fun `inhale swells glow rays mist and horizon as breath fills`() {
        val early = WorldChanting.params(breath(BreathKind.INHALE, 0.1f, 0.6f), true, false)
        val full = WorldChanting.params(breath(BreathKind.INHALE, 0.95f, 0.6f), true, false)
        assertTrue(full.glow > early.glow)
        assertTrue(full.rayAlpha > early.rayAlpha)
        assertTrue(full.mistLift > early.mistLift)
        assertTrue(full.horizonLift > early.horizonLift)
        assertTrue("motes stream inward", full.moteDrift < 0f)
        assertFalse(full.frozen)
    }

    @Test
    fun `exhale softens brightness while rays lengthen outward`() {
        val start = WorldChanting.params(breath(BreathKind.EXHALE, 0.95f, -0.6f), true, false)
        val end = WorldChanting.params(breath(BreathKind.EXHALE, 0.05f, -0.6f), true, false)
        assertTrue(end.glow < start.glow)
        assertTrue(end.rayAlpha < start.rayAlpha)
        assertTrue(end.mistLift < start.mistLift)
        assertTrue("rays reach further as they dim", end.rayReach > start.rayReach)
        assertTrue("motes drift outward", end.moteDrift > 0f)
    }

    @Test
    fun `holds freeze the world except a subtle glow pulse`() {
        for (kind in listOf(BreathKind.HOLD_FULL, BreathKind.HOLD_EMPTY)) {
            val f = if (kind == BreathKind.HOLD_FULL) 1f else 0f
            val a = WorldChanting.params(breath(kind, f, 0f), true, false, holdPulse = 0f)
            val b = WorldChanting.params(breath(kind, f, 0f), true, false, holdPulse = 1f)
            assertTrue(a.frozen)
            assertEquals(0f, a.moteRate)
            assertEquals(0f, a.moteDrift)
            assertEquals(a.mistAlpha, b.mistAlpha)
            assertEquals(a.mistLift, b.mistLift)
            assertEquals(a.rayAlpha, b.rayAlpha)
            assertEquals(a.rayReach, b.rayReach)
            assertEquals(a.horizonLift, b.horizonLift)
            assertTrue(
                "glow pulse stays subtle",
                b.glow - a.glow in 0f..WorldChanting.HOLD_GLOW_PULSE_MAX + 0.0001f
            )
            assertEquals(0, WorldChanting.moteBudget(a, home = false))
        }
    }

    @Test
    fun `reduced motion and stopped sessions get one still environment`() {
        val reduced = WorldChanting.params(breath(BreathKind.INHALE, 0.9f, 0.8f), true, true)
        val stopped = WorldChanting.params(breath(BreathKind.EXHALE, 0.1f, -0.8f), false, false)
        val still = WorldChanting.params(breath(BreathKind.STILL, 0.2f, 0f), true, false)
        assertEquals(reduced, stopped)
        assertEquals(reduced, still)
        assertTrue(reduced.frozen)
        assertEquals(0f, reduced.moteRate)
    }

    @Test
    fun `pulse breaths swell less than full breaths`() {
        val full = WorldChanting.params(breath(BreathKind.INHALE, 0.8f, 0.8f, amp = 1f), true, false)
        val pulse = WorldChanting.params(breath(BreathKind.PULSE, 0.8f, 0.8f, amp = 0.45f), true, false)
        assertTrue(pulse.glow < full.glow)
        assertTrue(pulse.rayAlpha < full.rayAlpha)
    }

    @Test
    fun `chant swells on inhale rests in hold and resolves on exhale`() {
        val inhaleFull = WorldChanting.chantSwell(breath(BreathKind.INHALE, 0.95f, 0.5f), false)
        val holdFull = WorldChanting.chantSwell(breath(BreathKind.HOLD_FULL, 1f, 0f), false)
        val exhaleEnd = WorldChanting.chantSwell(breath(BreathKind.EXHALE, 0.05f, -0.5f), false)
        assertTrue(inhaleFull > exhaleEnd)
        assertTrue(holdFull > exhaleEnd)
        // Reduced motion: one steady level, no swell.
        assertEquals(
            WorldChanting.chantSwell(breath(BreathKind.INHALE, 0.95f, 0.5f), true),
            WorldChanting.chantSwell(breath(BreathKind.EXHALE, 0.05f, -0.5f), true)
        )
    }

    @Test
    fun `gain is gentle ducked and mute is absolute`() {
        val b = breath(BreathKind.INHALE, 0.9f, 0.6f)
        val on = WorldAmbienceSettings(enabled = true, level = 1f, muted = false)
        val gain = WorldChanting.effectiveGain(on, b, ducked = false)
        assertTrue(gain in 0f..WorldChanting.MAX_GAIN)
        val ducked = WorldChanting.effectiveGain(on, b, ducked = true)
        assertTrue("ducks under voice", ducked < gain)
        assertEquals(0f, WorldChanting.effectiveGain(on.copy(muted = true), b, false))
        assertEquals(0f, WorldChanting.effectiveGain(on.copy(enabled = false), b, false))
        assertEquals(0f, WorldChanting.effectiveGain(on.copy(level = 0f), b, false))
        // Out-of-range level clamps instead of blasting.
        assertTrue(
            WorldChanting.effectiveGain(on.copy(level = 5f), b, false) <=
                WorldChanting.MAX_GAIN
        )
    }

    @Test
    fun `bell rings only through holds never on direct flips`() {
        assertTrue(WorldChanting.shouldBell(BreathKind.INHALE, BreathKind.HOLD_FULL))
        assertTrue(WorldChanting.shouldBell(BreathKind.HOLD_FULL, BreathKind.EXHALE))
        assertTrue(WorldChanting.shouldBell(BreathKind.EXHALE, BreathKind.HOLD_EMPTY))
        assertTrue(WorldChanting.shouldBell(BreathKind.HOLD_EMPTY, BreathKind.INHALE))
        assertFalse(WorldChanting.shouldBell(BreathKind.INHALE, BreathKind.EXHALE))
        assertFalse(WorldChanting.shouldBell(BreathKind.EXHALE, BreathKind.INHALE))
        assertFalse(WorldChanting.shouldBell(BreathKind.PULSE, BreathKind.PULSE))
        assertFalse(WorldChanting.shouldBell(BreathKind.NATURAL, BreathKind.NATURAL))
    }

    @Test
    fun `mote budget is capped and zero when hidden or frozen`() {
        val lively = WorldChanting.params(breath(BreathKind.INHALE, 0.6f, 1f), true, false)
        assertTrue(
            WorldChanting.moteBudget(lively, home = false) <=
                WorldChanting.MAX_MOTES_SESSION
        )
        assertTrue(
            WorldChanting.moteBudget(lively, home = true) <=
                WorldChanting.MAX_MOTES_HOME
        )
        assertEquals(0, WorldChanting.moteBudget(lively, home = false, surfaceVisible = false))
    }

    @Test
    fun `all environment parameters stay in range`() {
        for (kind in BreathKind.entries) {
            for (f in listOf(0f, 0.25f, 0.5f, 0.75f, 1f)) {
                for (flow in listOf(-1f, 0f, 1f)) {
                    val p = WorldChanting.params(breath(kind, f, flow), true, false, 0.5f)
                    assertTrue(p.glow in 0f..1f)
                    assertTrue(p.mistAlpha in 0f..1f)
                    assertTrue(p.mistLift in 0f..1f)
                    assertTrue(p.rayAlpha in 0f..1f)
                    assertTrue(p.horizonLift in 0f..1f)
                    assertTrue(p.moteRate in 0f..1f)
                    assertTrue(p.moteDrift in -1f..1f)
                    assertTrue(p.rayReach >= 1f)
                }
            }
        }
    }
}
