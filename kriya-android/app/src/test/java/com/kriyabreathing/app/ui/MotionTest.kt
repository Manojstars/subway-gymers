package com.kriyabreathing.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v0.9.1 motion system guardrails (Master Prompt §4): durations
 * inside 150–300 ms, reduced motion is a movement-free 120 ms
 * fade, tab direction follows tab order, stagger is capped, and
 * easing curves have exact endpoints.
 */
class MotionTest {

    @Test
    fun durationsWithinMasterPromptBounds() {
        assertEquals(150, KriyaMotion.MicroMs)
        assertEquals(220, KriyaMotion.StandardMs)
        assertEquals(300, KriyaMotion.CeremonyMs)
        listOf(KriyaMotion.MicroMs, KriyaMotion.StandardMs, KriyaMotion.CeremonyMs)
            .forEach { assertTrue("$it outside 150..300", it in 150..300) }
        assertEquals(KriyaMotion.MicroMs, Tokens.MotionMicroMs)
        assertEquals(KriyaMotion.StandardMs, Tokens.MotionStandardMs)
        assertEquals(KriyaMotion.CeremonyMs, Tokens.MotionCeremonyMs)
    }

    @Test
    fun pressAndEnterScalesAreSubtle() {
        assertEquals(0.97f, KriyaMotion.PressScale, 0.0001f)
        assertEquals(0.96f, KriyaMotion.EnterScale, 0.0001f)
        assertTrue(KriyaMotion.ExitScale > KriyaMotion.EnterScale)
        assertTrue(KriyaMotion.ExitScale < 1f)
    }

    @Test
    fun tabSwitchFadesThroughInTabDirection() {
        val forward = KriyaMotion.plan(fromTab = 0, toTab = 2, fromDepth = 0, toDepth = 0)
        assertEquals(KriyaMotion.Kind.TAB, forward.kind)
        assertEquals(1, forward.direction)
        assertTrue(forward.fadeThrough)
        assertEquals(KriyaMotion.StandardMs, forward.durationMs)
        assertTrue(forward.slideFraction in 0f..0.25f)

        val back = KriyaMotion.plan(fromTab = 2, toTab = 0, fromDepth = 0, toDepth = 0)
        assertEquals(KriyaMotion.Kind.TAB, back.kind)
        assertEquals(-1, back.direction)

        val adjacent = KriyaMotion.plan(fromTab = 1, toTab = 2, fromDepth = 0, toDepth = 0)
        assertEquals(1, adjacent.direction)
    }

    @Test
    fun pushAndPopFollowDepth() {
        val push = KriyaMotion.plan(fromTab = 0, toTab = null, fromDepth = 0, toDepth = 1)
        assertEquals(KriyaMotion.Kind.PUSH, push.kind)
        assertEquals(1, push.direction)
        assertEquals(KriyaMotion.EnterScale, push.enterScale, 0.0001f)

        val pop = KriyaMotion.plan(fromTab = null, toTab = 1, fromDepth = 1, toDepth = 0)
        assertEquals(KriyaMotion.Kind.POP, pop.kind)
        assertEquals(-1, pop.direction)

        // Same-depth detail swap (lesson → technique detail) pushes.
        val swap = KriyaMotion.plan(fromTab = null, toTab = null, fromDepth = 1, toDepth = 1)
        assertEquals(KriyaMotion.Kind.PUSH, swap.kind)

        // Same tab re-selected: gentle fade, no travel.
        val same = KriyaMotion.plan(fromTab = 1, toTab = 1, fromDepth = 0, toDepth = 0)
        assertEquals(KriyaMotion.Kind.FADE, same.kind)
        assertEquals(0, same.direction)
        assertEquals(0f, same.slideFraction, 0.0001f)
    }

    @Test
    fun sessionEntryIsCeremony() {
        val plan = KriyaMotion.plan(
            fromTab = null, toTab = null, fromDepth = 1, toDepth = 3, ceremony = true
        )
        assertEquals(KriyaMotion.Kind.CEREMONY, plan.kind)
        assertEquals(KriyaMotion.CeremonyMs, plan.durationMs)
        assertEquals(0, plan.direction)
        assertEquals(KriyaMotion.EnterScale, plan.enterScale, 0.0001f)
    }

    @Test
    fun reducedMotionIsMovementFreeFadeEverywhere() {
        val plans = listOf(
            KriyaMotion.plan(0, 2, 0, 0, reducedMotion = true),
            KriyaMotion.plan(0, null, 0, 1, reducedMotion = true),
            KriyaMotion.plan(null, 0, 2, 0, reducedMotion = true),
            KriyaMotion.plan(null, null, 1, 3, ceremony = true, reducedMotion = true)
        )
        plans.forEach { plan ->
            assertEquals(KriyaMotion.Kind.REDUCED, plan.kind)
            assertEquals(120, plan.durationMs)
            assertEquals(0, plan.direction)
            assertEquals(0f, plan.slideFraction, 0.0001f)
            assertEquals(1f, plan.enterScale, 0.0001f)
        }
    }

    @Test
    fun staggerIsCappedAndReducedMotionFree() {
        assertEquals(0, KriyaMotion.staggerDelayMs(0))
        assertEquals(24, KriyaMotion.staggerDelayMs(1))
        assertEquals(7 * 24, KriyaMotion.staggerDelayMs(7))
        // Cap: item 8 onwards never waits.
        assertEquals(0, KriyaMotion.staggerDelayMs(8))
        assertEquals(0, KriyaMotion.staggerDelayMs(100))
        assertEquals(0, KriyaMotion.staggerDelayMs(-1))
        assertTrue(KriyaMotion.staggerApplies(0))
        assertTrue(KriyaMotion.staggerApplies(7))
        assertFalse(KriyaMotion.staggerApplies(8))
        // Reduced motion: no stagger at all.
        assertEquals(0, KriyaMotion.staggerDelayMs(3, reducedMotion = true))
        assertFalse(KriyaMotion.staggerApplies(3, reducedMotion = true))
        // Worst-case total reveal stays snappy.
        assertTrue(KriyaMotion.staggerDelayMs(7) + KriyaMotion.StandardMs <= 400)
    }

    @Test
    fun easingEndpointsAreExactAndMonotonic() {
        val easings = listOf(
            KriyaMotion.Emphasized, KriyaMotion.Decelerate,
            KriyaMotion.Standard, KriyaMotion.Accelerate
        )
        easings.forEach { easing ->
            assertEquals(0f, easing.transform(0f), 0.0001f)
            assertEquals(1f, easing.transform(1f), 0.0001f)
            var previous = 0f
            for (i in 1..20) {
                val value = easing.transform(i / 20f)
                assertTrue("non-monotonic at $i: $value < $previous", value >= previous)
                assertTrue(value in 0f..1f)
                previous = value
            }
        }
    }

    @Test
    fun springsAreUnderdampedButSettling() {
        listOf(
            KriyaMotion.pressSpring<Float>(),
            KriyaMotion.indicatorSpring<Float>(),
            KriyaMotion.nodeSpring<Float>()
        ).forEach { spring ->
            assertTrue(spring.dampingRatio in 0.3f..0.9f)
            assertTrue(spring.stiffness > 0f)
        }
    }

    @Test
    fun sentenceChunksKeepEveryWordInOrder() {
        assertEquals(emptyList<String>(), KriyaMotion.sentenceChunks(""))
        assertEquals(emptyList<String>(), KriyaMotion.sentenceChunks("   "))
        assertEquals(
            listOf("Sit tall.", "Breathe slowly.", "Rest now"),
            KriyaMotion.sentenceChunks("Sit tall. Breathe slowly. Rest now")
        )
        assertEquals(
            listOf("Ready?", "Yes!"),
            KriyaMotion.sentenceChunks("Ready? Yes!")
        )
        // Devanagari danda ends a sentence too.
        assertEquals(
            listOf("शांत बैठो।", "साँस लो।"),
            KriyaMotion.sentenceChunks("शांत बैठो। साँस लो।")
        )
        // Decimals and abbreviations without following space stay whole.
        assertEquals(
            listOf("Hold 4.5 counts.", "Then release."),
            KriyaMotion.sentenceChunks("Hold 4.5 counts. Then release.")
        )
        // Joining chunks reproduces the reply (whitespace collapsed).
        val reply = "One breath.  Two breaths!\nThree?"
        assertEquals(
            "One breath. Two breaths! Three?",
            KriyaMotion.sentenceChunks(reply).joinToString(" ")
        )
    }
}
