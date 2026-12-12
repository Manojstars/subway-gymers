package com.kriyabreathing.app.session

import com.kriyabreathing.app.data.Techniques
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgramsTest {

    @Test
    fun scaledMinutesShortStandardLong() {
        assertEquals(5, Programs.scaledMinutes(10, SessionScale.SHORT))
        assertEquals(10, Programs.scaledMinutes(10, SessionScale.STANDARD))
        assertEquals(15, Programs.scaledMinutes(10, SessionScale.LONG))
    }

    @Test
    fun scaledMinutesClamps() {
        // Short never drops below 2 minutes; Long caps at 45.
        assertEquals(2, Programs.scaledMinutes(3, SessionScale.SHORT))
        assertEquals(45, Programs.scaledMinutes(60, SessionScale.LONG))
    }

    @Test
    fun hongSauPlanHasPrepCalibrationAndStillness() {
        val plan = Programs.build(
            Techniques.byIdOrSilence("hong_sau"),
            SessionOptions(minutes = 3)
        )
        assertTrue(plan.preSteps.isNotEmpty())
        assertTrue(plan.preSteps.any { it.kind == StepKind.CALIBRATE })
        assertTrue(plan.postSteps.any { it.kind == StepKind.STILLNESS })
        assertEquals(3 * 60_000L, plan.limitMs)
        assertTrue(plan.totalMs > 0)
    }

    @Test
    fun silencePlanScalesWithMinutes() {
        val plan = Programs.build(
            Techniques.silence,
            SessionOptions(minutes = 10)
        )
        assertTrue(plan.totalMs >= 10 * 60_000L)
        assertTrue(plan.cycleSteps.isNotEmpty() || plan.preSteps.isNotEmpty())
    }

    @Test
    fun eightStrokeCycleHasEightStrokesPlusExhale() {
        val plan = Programs.build(
            Techniques.byIdOrSilence("eight_stroke"),
            SessionOptions(minutes = 5)
        )
        assertEquals(9, plan.cycleSteps.size)
        assertEquals(8, plan.cycleSteps.count { it.segmentInhale })
        assertTrue(plan.cycleSteps.all { it.millis > 0 })
    }

    @Test
    fun everyGuidedTechniqueBuildsAPositivePlan() {
        Techniques.guided.forEach { technique ->
            val plan = Programs.build(technique, SessionOptions(minutes = 5))
            assertTrue("${technique.id} totalMs", plan.totalMs > 0)
            val all = plan.preSteps + plan.cycleSteps + plan.postSteps
            assertTrue("${technique.id} steps", all.isNotEmpty())
            assertTrue("${technique.id} step millis", all.all { it.millis > 0 })
        }
    }

    @Test
    fun unknownTechniqueFallsBackSafely() {
        val plan = Programs.build(
            Techniques.byIdOrSilence("hong_sau").copy(id = "does_not_exist"),
            SessionOptions(minutes = 3)
        )
        assertTrue(plan.totalMs > 0)
    }
}
