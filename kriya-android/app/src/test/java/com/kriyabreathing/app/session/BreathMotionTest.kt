package com.kriyabreathing.app.session

import com.kriyabreathing.app.data.Techniques
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v0.3.0: the phase→breath-motion mapping is where "Babaji breathes
 * with you" lives or dies. These tests pin the truth per technique:
 * strokes accumulate, holds rest, pulse breaths exhale first, silence
 * breathes naturally.
 */
class BreathMotionTest {

    private fun motion(step: Step, p: Float): BreathMotionState =
        BreathMotion.fromStep(step, p, (step.millis * p).toLong())

    @Test
    fun eightStrokeAccumulatesThenReleasesInOneExhale() {
        val plan = Programs.build(
            Techniques.byIdOrSilence("eight_stroke"),
            SessionOptions(minutes = 5)
        )
        val strokes = plan.cycleSteps.filter { it.segmentInhale }
        assertEquals(8, strokes.size)
        // Each stroke breathes in, and Babaji is fuller after each one.
        var prev = -1f
        strokes.forEach { step ->
            val mid = motion(step, 0.5f)
            assertEquals(BreathKind.INHALE, mid.kind)
            assertTrue("stroke airflow in", mid.airflow > 0f)
            val end = motion(step, 1f).fullness
            assertTrue("stroke fullness accumulates", end > prev)
            prev = end
        }
        assertTrue("eight strokes end nearly full", prev > 0.9f)
        // One long exhale releases everything.
        val exhale = plan.cycleSteps.last()
        assertEquals(BreathKind.EXHALE, motion(exhale, 0.5f).kind)
        assertTrue(motion(exhale, 0.5f).airflow < 0f)
        assertTrue(motion(exhale, 0f).fullness > 0.9f)
        assertTrue(motion(exhale, 1f).fullness < 0.1f)
        // Strokes are partial breaths: smaller amplitude than a full breath.
        assertTrue(motion(strokes.first(), 0.5f).amplitude < 1f)
    }

    @Test
    fun oneMinuteBreathFillsHoldsFullThenEmpties() {
        val plan = Programs.build(
            Techniques.byIdOrSilence("one_minute"),
            SessionOptions(minutes = 5, ombLevel = 2)
        )
        val (inhale, hold, exhale) = plan.cycleSteps
        assertEquals(BreathKind.INHALE, motion(inhale, 0.5f).kind)
        assertTrue(motion(inhale, 0f).fullness < 0.1f)
        assertTrue(motion(inhale, 1f).fullness > 0.95f)
        assertTrue(motion(inhale, 0.5f).airflow > 0f)

        assertEquals(BreathKind.HOLD_FULL, motion(hold, 0.5f).kind)
        assertEquals(0f, motion(hold, 0.5f).airflow, 0.001f)
        // Held full with only a tiny settle — never draining.
        assertTrue(motion(hold, 0.5f).fullness in 0.96f..1.0f)
        assertTrue(motion(hold, 0f).fullness > 0.98f)
        assertTrue(motion(hold, 1f).fullness > 0.98f)

        assertEquals(BreathKind.EXHALE, motion(exhale, 0.5f).kind)
        assertTrue(motion(exhale, 0.5f).airflow < 0f)
        assertTrue(motion(exhale, 1f).fullness < 0.1f)
    }

    @Test
    fun segmentedStrokesBreatheInThenOut() {
        val plan = Programs.build(
            Techniques.byIdOrSilence("segmented"),
            SessionOptions(minutes = 5, ratioIn = 4, ratioOut = 4)
        )
        val ins = plan.cycleSteps.filter { it.segmentInhale }
        val outs = plan.cycleSteps.filter { !it.segmentInhale }
        assertTrue(ins.isNotEmpty() && outs.isNotEmpty())
        ins.forEach {
            assertEquals(BreathKind.INHALE, motion(it, 0.5f).kind)
            assertTrue(motion(it, 0.5f).airflow > 0f)
        }
        outs.forEach {
            assertEquals(BreathKind.EXHALE, motion(it, 0.5f).kind)
            assertTrue(motion(it, 0.5f).airflow < 0f)
        }
        // Full at the turn, empty at the end.
        assertTrue(motion(ins.last(), 1f).fullness > 0.9f)
        assertTrue(motion(outs.last(), 1f).fullness < 0.1f)
    }

    @Test
    fun breathOfFireExhalesFirstInQuickSmallBreaths() {
        val plan = Programs.build(
            Techniques.byIdOrSilence("breath_of_fire"),
            SessionOptions(minutes = 5, bofPace = 1f)
        )
        val pulse = plan.cycleSteps.first { it.kind == StepKind.PULSE && it.pulseRate >= 1f }
        // First half of the cycle: navel in — exhale, fullness falls.
        val earlyOut = BreathMotion.fromStep(pulse, 0f, 100)
        val lateOut = BreathMotion.fromStep(pulse, 0f, 400)
        assertEquals(BreathKind.PULSE, earlyOut.kind)
        assertTrue(earlyOut.airflow < 0f)
        assertTrue("exhale half drains", lateOut.fullness < earlyOut.fullness)
        // Second half: release — inhale, fullness rises.
        val earlyIn = BreathMotion.fromStep(pulse, 0f, 600)
        val lateIn = BreathMotion.fromStep(pulse, 0f, 900)
        assertTrue(earlyIn.airflow > 0f)
        assertTrue("inhale half fills", lateIn.fullness > earlyIn.fullness)
        // Quick and small: amplitude well below a full breath, swing narrow.
        assertTrue(earlyOut.amplitude < 0.6f)
        assertTrue(lateIn.fullness - lateOut.fullness < 0.3f)
    }

    @Test
    fun satKriyaPulseFollowsSatNaam() {
        val plan = Programs.build(
            Techniques.byIdOrSilence("sat_kriya"),
            SessionOptions(minutes = 3)
        )
        // Built-up tempo segment (rounds ramp gently first, v0.8.2).
        val pulse = plan.cycleSteps.filter { it.kind == StepKind.PULSE }
            .maxByOrNull { it.pulseRate }!!
        // SAT (first half): navel pulls in — air out. NAAM: release — air in.
        val sat = BreathMotion.fromStep(pulse, 0f, 300)
        val naam = BreathMotion.fromStep(pulse, 0f, 950)
        assertTrue(sat.airflow < 0f)
        assertTrue(naam.airflow > 0f)
    }

    @Test
    fun silenceBreathesNaturallyFiveAndAHalfEachWay() {
        val plan = Programs.build(Techniques.silence, SessionOptions(minutes = 10))
        val sit = plan.cycleSteps.first { it.kind == StepKind.STILLNESS }
        val start = BreathMotion.fromStep(sit, 0f, 0)
        val peak = BreathMotion.fromStep(sit, 0f, BreathMotion.NATURAL_IN_MS)
        val trough = BreathMotion.fromStep(
            sit, 0f, BreathMotion.NATURAL_IN_MS + BreathMotion.NATURAL_OUT_MS
        )
        assertEquals(BreathKind.NATURAL, start.kind)
        assertTrue("breath peaks after the inhale", peak.fullness > start.fullness)
        assertTrue("breath empties after the exhale", trough.fullness < peak.fullness)
        assertTrue(BreathMotion.fromStep(sit, 0f, 2_750).airflow > 0f)
        assertTrue(BreathMotion.fromStep(sit, 0f, 8_250).airflow < 0f)
        // Natural breathing is gentle: never near a forced full breath.
        assertTrue(peak.fullness < 0.75f)
    }

    @Test
    fun hongSauFollowsTheCalibratedRhythm() {
        val cycles = Programs.hongSauCycles(inMs = 2_310, outMs = 3_190)
        val hong = motion(cycles[0], 0.5f)
        val sau = motion(cycles[1], 0.5f)
        assertEquals(BreathKind.INHALE, hong.kind)
        assertTrue(hong.airflow > 0f)
        assertEquals(BreathKind.EXHALE, sau.kind)
        assertTrue(sau.airflow < 0f)
        assertTrue(motion(cycles[0], 1f).fullness > 0.8f)
        assertTrue(motion(cycles[1], 1f).fullness < 0.1f)
    }

    @Test
    fun holdEmptyRestsReleased() {
        val hold = Step(
            millis = 5_000, phaseLabel = "Hold",
            fillFrom = 0.05f, fillTo = 0.05f
        )
        val m = motion(hold, 0.5f)
        assertEquals(BreathKind.HOLD_EMPTY, m.kind)
        assertEquals(0f, m.airflow, 0.001f)
        assertTrue(m.fullness < 0.1f)
    }

    @Test
    fun mantraAndCalibrationBreatheNaturally() {
        val antar = Programs.build(
            Techniques.byIdOrSilence("antar_naad"),
            SessionOptions(minutes = 5)
        )
        val mantra = antar.cycleSteps.first { it.kind == StepKind.MANTRA }
        assertEquals(
            BreathKind.NATURAL,
            BreathMotion.fromStep(mantra, 0.5f, 3_000).kind
        )
        val hs = Programs.build(
            Techniques.byIdOrSilence("hong_sau"),
            SessionOptions(minutes = 3)
        )
        val calib = hs.preSteps.first { it.kind == StepKind.CALIBRATE }
        assertEquals(
            BreathKind.NATURAL,
            BreathMotion.fromStep(calib, 0.5f, 4_000).kind
        )
    }

    @Test
    fun motionStaysInRangeForEveryTechnique() {
        Techniques.guided.forEach { technique ->
            val plan = Programs.build(technique, SessionOptions(minutes = 5))
            val all = plan.preSteps + plan.cycleSteps + plan.postSteps
            all.forEach { step ->
                listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { p ->
                    val m = motion(step, p)
                    assertTrue(
                        "${technique.id} fullness in range",
                        m.fullness in 0f..1f
                    )
                    assertTrue(
                        "${technique.id} airflow in range",
                        m.airflow in -1f..1f
                    )
                    assertTrue(
                        "${technique.id} amplitude in range",
                        m.amplitude in 0f..1f
                    )
                }
            }
        }
    }

    @Test
    fun idleBreathingIsBarelyThere() {
        val low = BreathMotion.idle(0)
        val high = BreathMotion.idle(BreathMotion.IDLE_IN_MS)
        assertTrue(high.fullness > low.fullness)
        assertTrue("idle swing stays subtle", high.fullness - low.fullness < 0.3f)
        assertTrue(low.amplitude < 0.5f)
    }
}
