package com.kriyabreathing.app

import com.kriyabreathing.app.data.Artwork
import com.kriyabreathing.app.data.ImageFit
import com.kriyabreathing.app.data.Techniques
import com.kriyabreathing.app.data.anchorsFor
import com.kriyabreathing.app.session.BreathKind
import com.kriyabreathing.app.session.BreathMotion
import com.kriyabreathing.app.session.Programs
import com.kriyabreathing.app.session.SessionOptions
import com.kriyabreathing.app.session.StepKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v0.8.2 — Manu: "overall breathing slower; Babaji photo not
 * matching grid / make it fit."
 *
 * Tempo: idle/home 12 s cycle (5/min), coherent natural 5.5/5.5,
 * F1 defaults toward ~6/min resonance, staircase strokes slower,
 * pump rounds ramp gently to their lineage tempo. Named ratios
 * (Come Back 5-5-5, One-Minute levels, Hong-Sau prep 8-8-8) are
 * unchanged; Hong-Sau practice stays calibrated to the user.
 *
 * Fit: focal-point crop math keeps the face in frame on wide
 * banners, and figure anchors sit on the measured face/heart.
 */
class SlowTempoFitTest {

    private fun plan(id: String, options: SessionOptions = SessionOptions(minutes = 5)) =
        Programs.build(Techniques.byIdOrSilence(id), options)

    @Test
    fun idleAndNaturalPacesAreSlow() {
        assertEquals(12_000L, BreathMotion.IDLE_IN_MS + BreathMotion.IDLE_OUT_MS)
        assertEquals(5_500L, BreathMotion.NATURAL_IN_MS)
        assertEquals(5_500L, BreathMotion.NATURAL_OUT_MS)
    }

    @Test
    fun f1SlowDefaultsTowardResonance() {
        // Settle breaths (every program's opening): 5 s in, 6 s out.
        val eight = plan("eight_stroke")
        assertEquals(5_000L, eight.preSteps[0].millis)
        assertEquals(6_000L, eight.preSteps[1].millis)
        // Sitali / Sitkari counted breaths: coherent 5.5/5.5.
        assertEquals(listOf(5_500L, 5_500L), plan("sitali").cycleSteps.take(2).map { it.millis })
        assertEquals(listOf(5_500L, 5_500L), plan("sitkari").cycleSteps.take(2).map { it.millis })
        // Long Deep: 5 in, 6 out (5.45/min, was 4/6).
        val longDeep = Programs.build(Techniques.longDeep, SessionOptions(minutes = 5))
        assertEquals(listOf(5_000L, 6_000L), longDeep.cycleSteps.map { it.millis })
        // Vipareeta Karani already 5/6 — unchanged.
        assertEquals(listOf(5_000L, 6_000L), plan("vipareeta_karani").cycleSteps.map { it.millis })
        // Meditation Basics cycle already 5/6 — unchanged.
        assertEquals(listOf(5_000L, 6_000L), plan("meditation_basics").cycleSteps.map { it.millis })
    }

    @Test
    fun namedRatiosUnchanged() {
        // Come Back 5-5-5 is the source's named pattern.
        assertEquals(
            listOf(5_000L, 5_000L, 5_000L),
            plan("come_back", SessionOptions(minutes = 3)).cycleSteps.map { it.millis }
        )
        // One-Minute Breath default level 2 = 10-10-10.
        assertEquals(
            listOf(10_000L, 10_000L, 10_000L),
            plan("one_minute").cycleSteps.map { it.millis }
        )
        // Hong-Sau even-count preparation stays 8-8-8.
        val prep = plan("hong_sau", SessionOptions(minutes = 3)).preSteps
            .filter { it.phaseLabel == "Preparation" }
        assertTrue(prep.isNotEmpty() && prep.all { it.millis == 8_000L })
    }

    @Test
    fun staircaseStepsAreSlower() {
        val eight = plan("eight_stroke")
        val strokes = eight.cycleSteps.filter { it.segmentInhale }
        assertTrue("eight strokes at 1.25 s", strokes.all { it.millis == 1_250L })
        assertEquals("one long 6 s exhale", 6_000L, eight.cycleSteps.last().millis)
        val segmented = plan("segmented")
        assertTrue(
            "segmented strokes at 1.5 s",
            segmented.cycleSteps.all { it.millis == 1_500L }
        )
        // Chakra Anusandhana centre steps: 5 s at Standard.
        val chakra = plan("chakra_anusandhana")
        assertTrue(chakra.cycleSteps.filter { it.segmentCount == 7 }
            .all { it.millis == 5_000L })
        // Om Japa: 10 s per centre.
        assertTrue(plan("om_japa_chakras").cycleSteps.all { it.millis == 10_000L })
    }

    @Test
    fun pumpRoundsRampGentlyToLineageTempo() {
        // Breath of Fire default 1/s: 15 s @0.6, 15 s @0.8, 30 s @1.0.
        val bof = plan("breath_of_fire").cycleSteps
            .filter { it.kind == StepKind.PULSE && it.phaseLabel == "Breath of Fire" }
        assertEquals(listOf(0.6f, 0.8f, 1f), bof.take(3).map { it.pulseRate })
        assertEquals(listOf(15_000L, 15_000L, 30_000L), bof.take(3).map { it.millis })
        // Ego Eradicator shares the Breath of Fire ramp.
        val ego = plan("ego_eradicator").cycleSteps
            .filter { it.kind == StepKind.PULSE && it.phaseLabel == "Breath of Fire" }
        assertEquals(listOf(0.6f, 0.8f, 1f), ego.take(3).map { it.pulseRate })
        // Sat Kriya: 0.5 → 0.65 → 0.8 (lineage tempo once built up).
        val sat = plan("sat_kriya", SessionOptions(minutes = 3)).cycleSteps
            .filter { it.kind == StepKind.PULSE }
        assertEquals(listOf(0.5f, 0.65f, 0.8f), sat.map { it.pulseRate })
        assertEquals(180_000L, sat.sumOf { it.millis })
        // Figure swing also ramps: early amplitude below late.
        val step = bof.first()
        val early = BreathMotion.fromStep(step, 0f, 500)
        val late = BreathMotion.fromStep(step, 0f, 12_500)
        assertTrue("pump swing ramps up", late.amplitude > early.amplitude)
    }

    @Test
    fun crossfadeAndGlowAreSmoother() {
        // Smootherstep: slower than smoothstep near the ends.
        assertTrue(BreathMotion.crossfadeAlpha(0.25f) < 0.13f)
        assertTrue(BreathMotion.crossfadeAlpha(0.75f) > 0.87f)
        assertEquals(0.5f, BreathMotion.crossfadeAlpha(0.5f), 0.001f)
        // Glow swing is narrower than the old 0.18→0.80.
        val swing = BreathMotion.glowAlpha(1f, BreathKind.INHALE) -
            BreathMotion.glowAlpha(0f, BreathKind.EXHALE)
        assertTrue("glow swing gentle", swing in 0.3f..0.55f)
    }

    @Test
    fun focalBiasKeepsFaceInWideBanner() {
        // Square art in a 2.5:1 banner: 40% of height visible.
        val (visW, visH) = ImageFit.visibleFraction(2.5f)
        assertEquals(1f, visW, 0.001f)
        assertEquals(0.4f, visH, 0.001f)
        // Face at y=0.17: window must start at the top (bias -1),
        // never centre-crop through the chest.
        assertEquals(-1f, ImageFit.bias(0.17f, visH), 0.001f)
        // Cave figure at y=0.38 in a 1.45:1 welcome banner.
        val caveVis = ImageFit.visibleFraction(1.45f).second
        val caveBias = ImageFit.bias(0.38f, caveVis)
        val windowTop = (caveBias + 1f) / 2f * (1f - caveVis)
        assertTrue("cave face inside window",
            0.38f in windowTop..(windowTop + caveVis))
        assertTrue("cave crown inside window",
            0.31f >= windowTop)
        // Diary figure right of centre: horizontal bias on tall boxes.
        val tallVis = ImageFit.visibleFraction(0.6f)
        assertTrue(ImageFit.bias(0.73f, tallVis.first) > 0.5f)
        // Exact fit needs no bias.
        assertEquals(0f, ImageFit.bias(0.17f, 1f), 0.001f)
    }

    @Test
    fun anchorsSitOnMeasuredFaceAndHeart() {
        val hero = anchorsFor(Artwork.BABAJI_HERO)
        assertEquals(0.17f, hero.nose.second, 0.001f)
        assertEquals(0.37f, hero.heart.second, 0.001f)
        assertTrue("crown above nose above heart above navel",
            hero.crown.second < hero.nose.second &&
                hero.nose.second < hero.heart.second &&
                hero.heart.second < hero.navel.second)
        // Profile spine art: figure right of centre.
        assertTrue(anchorsFor(Artwork.BABAJI_SPINE).heart.first > 0.6f)
        // Inverted pose: head low in frame.
        assertTrue(anchorsFor(Artwork.POSE_VIPAREETA).nose.second > 0.6f)
        // Every seated pose focal point is in the upper third.
        listOf(
            Artwork.BABAJI_HERO, Artwork.POSE_PALMSUP, Artwork.POSE_SITALI,
            Artwork.POSE_KIRTAN, Artwork.POSE_ENERGIZATION, Artwork.EGOERADICATOR
        ).forEach {
            assertTrue("$it focal upper third", it.focalY <= 0.34f)
        }
    }
}
