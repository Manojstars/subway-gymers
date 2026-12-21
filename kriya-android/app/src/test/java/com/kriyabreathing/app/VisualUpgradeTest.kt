package com.kriyabreathing.app

import com.kriyabreathing.app.data.Artwork
import com.kriyabreathing.app.data.FigureMode
import com.kriyabreathing.app.data.MotionFamily
import com.kriyabreathing.app.data.TechniqueVisuals
import com.kriyabreathing.app.data.Techniques
import com.kriyabreathing.app.session.BreathKind
import com.kriyabreathing.app.session.BreathMotion
import com.kriyabreathing.app.session.Programs
import com.kriyabreathing.app.session.SessionOptions
import com.kriyabreathing.app.session.StepKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v0.8.0 visual upgrade: every guided technique has a picture and
 * a motion family, restricted entries stay still emblems, and the
 * F1–F4 motion families behave as named (staircase steps, pump
 * rates, frozen holds, bounded crossfade).
 */
class VisualUpgradeTest {

    @Test
    fun everyGuidedTechniqueMapsToArtworkModeAndFamily() {
        val all = Techniques.guided + Techniques.silence + Techniques.longDeep
        assertEquals(26, all.size)
        all.forEach { t ->
            val visual = TechniqueVisuals.forId(t.id)
            assertTrue("${t.id} has an explicit visual entry", visual != null)
            visual!!
            assertEquals("${t.id} map agrees with its record", t.artwork, visual.artwork)
            assertTrue(
                "${t.id} is animated (pose or crossfade), never a still emblem",
                visual.mode != FigureMode.STILL_EMBLEM
            )
        }
        // No stale entries for techniques that do not exist.
        assertEquals(all.map { it.id }.toSet(), TechniqueVisuals.mappedIds)
    }

    @Test
    fun mappingSpotChecksMatchTheBrief() {
        fun check(id: String, art: Artwork, mode: FigureMode, family: MotionFamily) {
            val v = TechniqueVisuals.forId(id)!!
            assertEquals("$id artwork", art, v.artwork)
            assertEquals("$id mode", mode, v.mode)
            assertEquals("$id family", family, v.family)
        }
        check("sat_kriya", Artwork.POSE_SATKRIYA, FigureMode.POSE, MotionFamily.F4_PUMP)
        check("antar_naad", Artwork.POSE_ANTARNAAD, FigureMode.POSE, MotionFamily.F2_STILLNESS)
        check("kirtan_kriya", Artwork.POSE_KIRTAN, FigureMode.POSE, MotionFamily.F2_STILLNESS)
        check("ego_eradicator", Artwork.EGOERADICATOR, FigureMode.POSE, MotionFamily.F4_PUMP)
        check("vipareeta_karani", Artwork.POSE_VIPAREETA, FigureMode.POSE, MotionFamily.F1_SLOW)
        check("sitali", Artwork.POSE_SITALI, FigureMode.POSE, MotionFamily.F1_SLOW)
        check("sitkari", Artwork.POSE_SITKARI, FigureMode.POSE, MotionFamily.F1_SLOW)
        check("shambhavi", Artwork.POSE_SHAMBHAVI, FigureMode.POSE, MotionFamily.F2_STILLNESS)
        check("trataka", Artwork.POSE_TRATAKA, FigureMode.POSE, MotionFamily.F2_STILLNESS)
        check("meditation_basics", Artwork.POSE_ENERGIZATION, FigureMode.POSE, MotionFamily.F1_SLOW)
        check("hong_sau", Artwork.BABAJI_HERO, FigureMode.CROSSFADE, MotionFamily.F1_SLOW)
        check("long_deep", Artwork.BABAJI_HERO, FigureMode.CROSSFADE, MotionFamily.F1_SLOW)
        check("silence", Artwork.POSE_PALMSUP, FigureMode.POSE, MotionFamily.F2_STILLNESS)
        check("eight_stroke", Artwork.BABAJI_HERO, FigureMode.CROSSFADE, MotionFamily.F3_STAIRCASE)
        check("segmented", Artwork.BABAJI_HERO, FigureMode.CROSSFADE, MotionFamily.F3_STAIRCASE)
        check("breath_of_fire", Artwork.BABAJI_HERO, FigureMode.CROSSFADE, MotionFamily.F4_PUMP)
        // No bhramari / alternate-nostril session exists, so their
        // pose renders must stay unmapped rather than invented onto
        // an unrelated technique.
        val usedArt = TechniqueVisuals.mappedIds.map { TechniqueVisuals.forId(it)!!.artwork }
        assertTrue(Artwork.POSE_BHRAMARI !in usedArt)
        assertTrue(Artwork.POSE_NADI !in usedArt)
    }

    @Test
    fun restrictedInfoEntriesAreStillEmblemsOnly() {
        assertTrue(Techniques.infoEntries.isNotEmpty())
        Techniques.infoEntries.forEach { entry ->
            val visual = TechniqueVisuals.infoVisual(entry)
            assertEquals("${entry.id} still emblem", FigureMode.STILL_EMBLEM, visual.mode)
            assertEquals("${entry.id} shared emblem art", Artwork.BABAJI_CAVE, visual.artwork)
            assertTrue(
                "${entry.id} has no guided visual entry",
                TechniqueVisuals.forId(entry.id) == null
            )
            assertTrue(
                "${entry.id} is not a guided technique",
                Techniques.guided.none { it.id == entry.id }
            )
        }
    }

    @Test
    fun staircaseStepsPlateauInsteadOfRamping() {
        // Easing itself: rises, then exactly flat on the tread.
        assertEquals(0f, BreathMotion.steppedEase(0f), 0.001f)
        assertEquals(1f, BreathMotion.steppedEase(BreathMotion.STEPPED_RISE_FRACTION), 0.001f)
        assertEquals(1f, BreathMotion.steppedEase(0.8f), 0.001f)
        assertEquals(1f, BreathMotion.steppedEase(1f), 0.001f)
        var prev = -1f
        listOf(0f, 0.2f, 0.4f, 0.55f, 0.8f, 1f).forEach { p ->
            val e = BreathMotion.steppedEase(p)
            assertTrue("stepped ease monotonic", e >= prev)
            prev = e
        }
        // Eight Stroke: each stroke reaches its tread and rests
        // there (fullness constant, airflow zero) before the next.
        val plan = Programs.build(
            Techniques.byIdOrSilence("eight_stroke"), SessionOptions(minutes = 5)
        )
        plan.cycleSteps.filter { it.segmentInhale }.forEach { step ->
            val tread = BreathMotion.fromStep(step, 0.7f, 875)
            val end = BreathMotion.fromStep(step, 1f, 1250)
            assertEquals("stroke tread is flat", tread.fullness, end.fullness, 0.001f)
            assertEquals("no air moves on the tread", 0f, tread.airflow, 0.001f)
            assertTrue(
                "stroke still climbs before the tread",
                BreathMotion.fromStep(step, 0.25f, 312).fullness < tread.fullness
            )
        }
        // Segmented exhale strokes step down the same way.
        val seg = Programs.build(
            Techniques.byIdOrSilence("segmented"),
            SessionOptions(minutes = 5, ratioIn = 4, ratioOut = 4)
        )
        seg.cycleSteps.filter { !it.segmentInhale }.forEach { step ->
            val tread = BreathMotion.fromStep(step, 0.7f, 1050)
            val end = BreathMotion.fromStep(step, 1f, 1500)
            assertEquals("segmented tread is flat", tread.fullness, end.fullness, 0.001f)
        }
    }

    @Test
    fun pumpRatesAndEqualHalves() {
        // Breath of Fire at its classic 2 cycles/s: 500 ms period,
        // exhale first, inhale second, equal halves.
        val bof = Programs.build(
            Techniques.byIdOrSilence("breath_of_fire"),
            SessionOptions(minutes = 5, bofPace = 2f)
        )
        // Rounds ramp gently (60% → 80% → full pace, v0.8.2).
        val bofSegments = bof.cycleSteps.filter {
            it.kind == StepKind.PULSE && it.phaseLabel == "Breath of Fire"
        }
        assertEquals(listOf(1.2f, 1.6f, 2f), bofSegments.take(3).map { it.pulseRate })
        val bofPulse = bofSegments.first { it.pulseRate == 2f }
        val out = BreathMotion.fromStep(bofPulse, 0f, 10_125)   // exhale half, post-ramp
        val `in` = BreathMotion.fromStep(bofPulse, 0f, 10_375)  // inhale half
        assertTrue("BoF exhales first", out.airflow < 0f)
        assertTrue("BoF inhales second", `in`.airflow > 0f)
        assertEquals(
            "BoF period is 500 ms at 2/s",
            out.fullness,
            BreathMotion.fromStep(bofPulse, 0f, 10_625).fullness, 0.001f
        )
        // Sat Kriya pumps at 0.8 cycles/s (one Sat-Naam ≈ 1.25 s).
        val sat = Programs.build(
            Techniques.byIdOrSilence("sat_kriya"), SessionOptions(minutes = 3)
        )
        val satSegments = sat.cycleSteps.filter { it.kind == StepKind.PULSE }
        assertEquals(listOf(0.5f, 0.65f, 0.8f), satSegments.map { it.pulseRate })
        val satPulse = satSegments.last()
        assertEquals(
            "Sat Kriya period is 1250 ms at 0.8/s",
            BreathMotion.fromStep(satPulse, 0f, 10_300).fullness,
            BreathMotion.fromStep(satPulse, 0f, 11_550).fullness, 0.001f
        )
        assertTrue(BreathMotion.fromStep(satPulse, 0f, 10_300).airflow < 0f)  // SAT
        assertTrue(BreathMotion.fromStep(satPulse, 0f, 10_950).airflow > 0f)  // NAAM
    }

    @Test
    fun holdsFreezeExactly() {
        val plan = Programs.build(
            Techniques.byIdOrSilence("one_minute"),
            SessionOptions(minutes = 5, ombLevel = 2)
        )
        val hold = plan.cycleSteps[1]
        val values = listOf(0f, 0.25f, 0.5f, 0.75f, 1f).map {
            BreathMotion.fromStep(hold, it, (hold.millis * it).toLong()).fullness
        }
        assertTrue("hold fullness never moves", values.all { it == values.first() })
        assertEquals(BreathKind.HOLD_FULL, BreathMotion.fromStep(hold, 0.5f, 5_000).kind)
        // Come Back 5-5-5 hold freezes too.
        val comeBack = Programs.build(
            Techniques.byIdOrSilence("come_back"), SessionOptions(minutes = 3)
        )
        val cbHold = comeBack.cycleSteps.first { it.phaseLabel == "Hold" }
        assertEquals(
            BreathMotion.fromStep(cbHold, 0f, 0).fullness,
            BreathMotion.fromStep(cbHold, 1f, cbHold.millis).fullness, 0.0f
        )
    }

    @Test
    fun stillnessIsMicroMotion() {
        val low = BreathMotion.natural(0)
        val high = BreathMotion.natural(BreathMotion.NATURAL_IN_MS)
        assertTrue("F2 swing stays micro", high.fullness - low.fullness in 0.05f..0.30f)
        assertTrue("F2 amplitude stays small", high.amplitude <= 0.5f)
    }

    @Test
    fun crossfadeScaleAndGlowStayInBounds() {
        assertEquals(0f, BreathMotion.crossfadeAlpha(0f), 0.001f)
        assertEquals(1f, BreathMotion.crossfadeAlpha(1f), 0.001f)
        assertEquals(0.5f, BreathMotion.crossfadeAlpha(0.5f), 0.001f)
        assertEquals("clamped below", 0f, BreathMotion.crossfadeAlpha(-0.5f), 0.001f)
        assertEquals("clamped above", 1f, BreathMotion.crossfadeAlpha(1.5f), 0.001f)
        var prev = -1f
        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { f ->
            val a = BreathMotion.crossfadeAlpha(f)
            assertTrue("alpha in 0..1", a in 0f..1f)
            assertTrue("alpha monotonic in fullness", a >= prev)
            prev = a
        }
        assertEquals(1f, BreathMotion.figureScale(0f), 0.001f)
        assertEquals(1.015f, BreathMotion.figureScale(1f), 0.001f)
        assertEquals("reduced motion never scales", 1f, BreathMotion.figureScale(1f, true), 0.001f)

        val glowEmpty = BreathMotion.glowAlpha(0f, BreathKind.EXHALE)
        val glowFull = BreathMotion.glowAlpha(1f, BreathKind.INHALE)
        assertTrue("glow follows fullness", glowFull > glowEmpty)
        assertTrue(glowEmpty in 0f..1f && glowFull in 0f..1f)
        val holdSteady = BreathMotion.glowAlpha(1f, BreathKind.HOLD_FULL, holdPulse = 0f)
        val holdPulsed = BreathMotion.glowAlpha(1f, BreathKind.HOLD_FULL, holdPulse = 1f)
        assertTrue("hold glow pulses while figure freezes", holdPulsed > holdSteady)
        assertEquals(
            "reduced motion glow is steady",
            holdSteady,
            BreathMotion.glowAlpha(1f, BreathKind.HOLD_FULL, holdPulse = 1f, reducedMotion = true),
            0.001f
        )
    }
}
