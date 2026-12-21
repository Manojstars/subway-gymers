package com.kriyabreathing.app.session

import kotlin.math.PI
import kotlin.math.sin

/**
 * v0.3.0 — "Babaji breathes with you".
 *
 * The figure no longer fills with gold; Babaji himself breathes, and his
 * breath is the guide. This object turns the engine's step clock into a
 * breath-motion state the figure renders:
 *
 *  - [fullness] 0..1 — how full Babaji's breath is right now. Drives the
 *    chest rise / figure expansion. It follows the same fillFrom→fillTo
 *    curve the programs already encode (Eight Stroke's eight partial
 *    inhales accumulate; One-Minute Breath fills 0→1), so every technique
 *    reads truthfully without new per-technique data.
 *  - [airflow] -1..1 — air moving in (+) or out (-), peaking mid-phase.
 *    Drives the visible air: motes stream toward his face on the inhale
 *    and drift away on the exhale.
 *  - [amplitude] 0..1 — how large the breath is (full breath 1, strokes
 *    0.6, rapid pulse breaths 0.45, natural 0.7). Scales particle rate
 *    and glow swing; scale follows fullness so strokes still end full.
 *  - [kind] — the phase kind, for semantics and easing choices.
 *
 * Pure and unit-tested (BreathMotionTest): the mapping from program
 * steps to breath motion is where correctness lives.
 */
enum class BreathKind { INHALE, HOLD_FULL, EXHALE, HOLD_EMPTY, NATURAL, PULSE, STILL }

data class BreathMotionState(
    val fullness: Float = 0.15f,
    val airflow: Float = 0f,
    val amplitude: Float = 1f,
    val kind: BreathKind = BreathKind.STILL
)

object BreathMotion {

    // Coherent / resonance pace: 5.5 s in + 5.5 s out ≈ 5.5/min.
    const val NATURAL_IN_MS = 5_500L
    const val NATURAL_OUT_MS = 5_500L
    // Idle/home figure: 6 s + 6 s = 12 s cycle = 5 breaths/min.
    const val IDLE_IN_MS = 6_000L
    const val IDLE_OUT_MS = 6_000L

    /** Breath motion for a program step at [progress] (0..1), [elapsedMs] into the step. */
    fun fromStep(step: Step, progress: Float, elapsedMs: Long): BreathMotionState {
        val p = progress.coerceIn(0f, 1f)
        return when (step.kind) {
            StepKind.PULSE -> pulse(step, elapsedMs)
            StepKind.STILLNESS, StepKind.REST, StepKind.CALIBRATE, StepKind.MANTRA ->
                natural(elapsedMs, base = naturalBase(step, p))
            StepKind.BREATH -> breath(step, p)
        }
    }

    /**
     * Natural breathing (Sit in Silence, stillness, mantra, calibration):
     * 5.5 s in, 5.5 s out. F2 stillness micro-motion (v0.8.0): the
     * swing is deliberately small (±0.12 fullness, amplitude 0.5) so
     * stillness reads as stillness, not as a guided breath.
     */
    fun natural(elapsedMs: Long, base: Float = 0.35f): BreathMotionState {
        val cycle = NATURAL_IN_MS + NATURAL_OUT_MS
        val t = ((elapsedMs % cycle) + cycle) % cycle
        return if (t < NATURAL_IN_MS) {
            val p = t.toFloat() / NATURAL_IN_MS
            BreathMotionState(
                fullness = clamp01(base + (easeInOut(p) - 0.5f) * 0.24f),
                airflow = sin(PI.toFloat() * p),
                amplitude = 0.5f,
                kind = BreathKind.NATURAL
            )
        } else {
            val p = (t - NATURAL_IN_MS).toFloat() / NATURAL_OUT_MS
            BreathMotionState(
                fullness = clamp01(base + (0.5f - easeInOut(p)) * 0.24f),
                airflow = -sin(PI.toFloat() * p),
                amplitude = 0.5f,
                kind = BreathKind.NATURAL
            )
        }
    }

    /** Barely-there idle breathing for the Home hero medallion. */
    fun idle(elapsedMs: Long): BreathMotionState {
        val cycle = IDLE_IN_MS + IDLE_OUT_MS
        val t = ((elapsedMs % cycle) + cycle) % cycle
        val curve = if (t < IDLE_IN_MS) easeInOut(t.toFloat() / IDLE_IN_MS)
        else 1f - easeInOut((t - IDLE_IN_MS).toFloat() / IDLE_OUT_MS)
        return BreathMotionState(
            fullness = 0.22f + curve * 0.26f,
            airflow = 0f,
            amplitude = 0.3f,
            kind = BreathKind.NATURAL
        )
    }

    // ------------------------------------------------------------------ kinds

    private fun breath(step: Step, p: Float): BreathMotionState {
        val delta = step.fillTo - step.fillFrom
        val amplitude = if (step.segmentCount > 0) 0.6f else 1f
        val isHold = step.ombPhase == 1 ||
            step.phaseLabel.contains("Hold", ignoreCase = true)
        // F3 staircase (v0.8.0): segmented/stroke steps move in a
        // quick step then plateau — stepped easing, not a sine.
        // Eight Stroke, Segmented Breath and the centre-by-centre
        // ascents (segmentCount > 0) all read as stairs.
        val stepped = step.segmentCount > 0
        return when {
            step.ombPhase == 0 || (step.ombPhase != 2 && delta > 0.005f) -> BreathMotionState(
                fullness = clamp01(
                    lerp(step.fillFrom, step.fillTo, if (stepped) steppedEase(p) else easeInOut(p))
                ),
                airflow = if (stepped) steppedAirflow(p) else sin(PI.toFloat() * p),
                amplitude = amplitude,
                kind = BreathKind.INHALE
            )
            step.ombPhase == 2 || delta < -0.005f -> BreathMotionState(
                fullness = clamp01(
                    lerp(step.fillFrom, step.fillTo, if (stepped) steppedEase(p) else easeOut(p))
                ),
                airflow = if (stepped) -steppedAirflow(p) else -sin(PI.toFloat() * p),
                amplitude = amplitude,
                kind = BreathKind.EXHALE
            )
            isHold -> {
                val full = step.fillFrom >= 0.5f
                // Holds freeze (v0.8.0): fullness is exactly constant
                // for the whole hold (box / 4-7-8 / One-Minute style);
                // only the glow may pulse, and that lives in the UI.
                BreathMotionState(
                    fullness = clamp01(step.fillFrom),
                    airflow = 0f,
                    amplitude = amplitude,
                    kind = if (full) BreathKind.HOLD_FULL else BreathKind.HOLD_EMPTY
                )
            }
            else -> BreathMotionState(
                fullness = clamp01(step.fillFrom),
                airflow = 0f,
                amplitude = amplitude,
                kind = BreathKind.STILL
            )
        }
    }

    /**
     * Rapid pulse breathing (Breath of Fire, Sat Kriya): the navel pulls
     * in on the out-breath, so each cycle exhales first, then inhales —
     * quick, small breaths around a mid fullness.
     */
    private fun pulse(step: Step, elapsedMs: Long): BreathMotionState {
        val rate = if (step.pulseRate > 0f) step.pulseRate else 1f
        val ph = ((elapsedMs * rate / 1000f) % 1f + 1f) % 1f
        // v0.8.2 gentler start: the pump's swing (and amplitude)
        // ramps from 60% to full over the first 10 s of a pulse
        // step, so Breath of Fire / Sat Kriya never slam in at
        // full depth. Tempo itself ramps in Programs.
        val ramp = 0.60f + 0.40f * (elapsedMs / 10_000f).coerceIn(0f, 1f)
        val centre = 0.41f
        val halfSwing = 0.11f * ramp
        return if (ph < 0.5f) {
            val q = ph * 2f
            BreathMotionState(
                fullness = lerp(centre + halfSwing, centre - halfSwing, easeInOut(q)),
                airflow = -sin(PI.toFloat() * q) * ramp,
                amplitude = 0.45f * ramp,
                kind = BreathKind.PULSE
            )
        } else {
            val q = (ph - 0.5f) * 2f
            BreathMotionState(
                fullness = lerp(centre - halfSwing, centre + halfSwing, easeInOut(q)),
                airflow = sin(PI.toFloat() * q) * ramp,
                amplitude = 0.45f * ramp,
                kind = BreathKind.PULSE
            )
        }
    }

    /** Where natural breathing centres itself during stillness/mantra steps. */
    private fun naturalBase(step: Step, p: Float): Float = when {
        // Antar Naad: the breath stays natural while the hands journey —
        // centre the breath a little higher as the hands rise.
        step.handFrom >= 0f -> 0.30f + 0.18f * lerp(step.handFrom, step.handTo, easeInOut(p))
        step.kind == StepKind.MANTRA ->
            lerp(step.fillFrom, step.fillTo, easeInOut(p)).coerceIn(0.25f, 0.65f)
        else -> 0.35f
    }

    // ------------------------------------------------- v0.8.0 figure mapping

    /**
     * Crossfade alpha of the inhale master over the exhale master:
     * eased fullness, always in 0..1. Full breath → inhale image,
     * empty → exhale image, holds sit wherever fullness froze.
     */
    fun crossfadeAlpha(fullness: Float): Float {
        // v0.8.2: smootherstep (quintic) instead of smoothstep —
        // the inhale image arrives and leaves more slowly at both
        // ends, so the crossfade never visibly "switches".
        val x = clamp01(fullness)
        return x * x * x * (x * (x * 6f - 15f) + 10f)
    }

    /** Subtle figure scale: 1.0 empty → 1.015 full; 1.0 if reduced motion. */
    fun figureScale(fullness: Float, reducedMotion: Boolean = false): Float =
        if (reducedMotion) 1f else 1f + 0.015f * clamp01(fullness)

    /**
     * Glow overlay alpha (0..1) following fullness. During a hold
     * the figure is frozen, so the glow alone pulses gently with
     * [holdPulse] (0..1, supplied by the UI clock); reduced motion
     * keeps the glow steady at the fullness level.
     */
    fun glowAlpha(
        fullness: Float,
        kind: BreathKind,
        holdPulse: Float = 0f,
        reducedMotion: Boolean = false
    ): Float {
        // v0.8.2: narrower, slower-feeling glow swing.
        val base = 0.24f + 0.46f * clamp01(fullness)
        val pulse = if (!reducedMotion &&
            (kind == BreathKind.HOLD_FULL || kind == BreathKind.HOLD_EMPTY)
        ) 0.06f * clamp01(holdPulse) else 0f
        return clamp01(base + pulse)
    }

    /**
     * Stepped easing for staircase strokes: the step completes in
     * the first ~65% of the stroke, then fullness plateaus exactly
     * until the next stroke — a stair tread, not a ramp.
     */
    fun steppedEase(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return if (x >= STEPPED_RISE_FRACTION) 1f
        else easeInOut(x / STEPPED_RISE_FRACTION)
    }

    /** Air moves only while the step is rising; still on the tread. */
    private fun steppedAirflow(p: Float): Float =
        if (p >= STEPPED_RISE_FRACTION) 0f
        else sin(PI.toFloat() * (p / STEPPED_RISE_FRACTION))

    const val STEPPED_RISE_FRACTION = 0.65f

    // ------------------------------------------------------------------ math

    private fun clamp01(v: Float) = v.coerceIn(0f, 1f)
    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    /** Smoothstep: gentle at both ends, like a breath arriving and completing. */
    private fun easeInOut(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }

    /** Exhale shape: releases readily at first, then settles slowly. */
    private fun easeOut(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return 1f - (1f - x) * (1f - x)
    }
}
