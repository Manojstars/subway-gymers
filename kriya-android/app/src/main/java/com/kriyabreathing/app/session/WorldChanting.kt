package com.kriyabreathing.app.session

import kotlin.math.abs

/**
 * World-chanting environment (v0.9.0 swarm, Worker 1 — Manu:
 * "make it feel as the world itself is chanting the babaji's
 * breathing").
 *
 * Pure breath-phase → environment + ambience mapping, unit-tested.
 * The same [BreathMotionState] that drives Babaji's figure drives
 * the world around him, so figure, landscape and sound share one
 * clock and can never drift apart:
 *
 *  - Inhale: temple/cave glow and light rays swell, mist lifts,
 *    motes stream inward, the distant chant swells.
 *  - Exhale: everything softens and settles; rays lengthen as
 *    they dim (light given out), motes drift outward, the chant
 *    resolves down.
 *  - Holds freeze: every parameter is a function of the frozen
 *    fullness only — the single exception is a subtle glow pulse
 *    (≤ [HOLD_GLOW_PULSE_MAX]) so a held breath still feels alive
 *    without the world moving. Motes rest (rate 0, drift 0).
 *  - Reduced motion / not running / stillness: one calm static
 *    environment, no motes. The chant, if on, holds a steady
 *    level instead of swelling.
 *
 * Tempo is untouched: this mapping only reads the existing
 * BreathMotion/session clock (v0.8.2 slower tempos preserved).
 * Initiation-only techniques are never guided or animated by
 * this layer — it renders behind whatever the session already
 * shows and adds no technique content of its own.
 */
data class WorldEnvParams(
    /** Temple/cave glow strength behind the figure, 0..1. */
    val glow: Float,
    /** Mist band opacity, 0..1. */
    val mistAlpha: Float,
    /** Mist lift: 0 settled low, 1 lifted high. */
    val mistLift: Float,
    /** Light-ray brightness, 0..1. */
    val rayAlpha: Float,
    /** Ray reach as a multiple of the scene half-width (1 = edge). */
    val rayReach: Float,
    /** Horizon/hills lift, 0..1 (the landscape itself rises). */
    val horizonLift: Float,
    /** Mote spawn rate 0..1 (scaled by the particle budget). */
    val moteRate: Float,
    /** Mote drift: -1 inward, +1 outward, 0 resting. */
    val moteDrift: Float,
    /** True when the world must not move (hold/reduced/still). */
    val frozen: Boolean
)

/** Practitioner controls for the world-chanting ambience. */
data class WorldAmbienceSettings(
    val enabled: Boolean = true,
    /** Level 0..1, gentle by design (see [WorldChanting.MAX_GAIN]). */
    val level: Float = 0.55f,
    /** Hard mute: silences world chanting (and the bed) at once. */
    val muted: Boolean = false
)

object WorldChanting {

    /** Absolute ceiling for the synth master gain — always gentle. */
    const val MAX_GAIN = 0.20f

    /** Duck factor while a voice cue speaks (bed sits under voice). */
    const val DUCK_FACTOR = 0.25f

    /** Largest glow change allowed during a frozen hold. */
    const val HOLD_GLOW_PULSE_MAX = 0.04f

    /** Particle caps (battery/perf guard). */
    const val MAX_MOTES_SESSION = 48
    const val MAX_MOTES_HOME = 24

    private val STATIC = WorldEnvParams(
        glow = 0.42f, mistAlpha = 0.30f, mistLift = 0.35f,
        rayAlpha = 0.26f, rayReach = 1.05f, horizonLift = 0.35f,
        moteRate = 0f, moteDrift = 0f, frozen = true
    )

    /**
     * Environment for [breath]. [holdPulse] is a 0..1 UI-clock
     * value used only for the subtle hold glow; it never moves
     * mist, rays, horizon or motes.
     */
    fun params(
        breath: BreathMotionState,
        running: Boolean,
        reducedMotion: Boolean,
        holdPulse: Float = 0f
    ): WorldEnvParams {
        if (reducedMotion || !running || breath.kind == BreathKind.STILL) return STATIC
        val f = breath.fullness.coerceIn(0f, 1f)
        val amp = breath.amplitude.coerceIn(0f, 1f)
        val flow = breath.airflow.coerceIn(-1f, 1f)
        return when (breath.kind) {
            BreathKind.HOLD_FULL, BreathKind.HOLD_EMPTY -> WorldEnvParams(
                // Frozen world: function of frozen fullness only,
                // plus the one permitted subtle glow pulse.
                glow = clamp01(0.34f + 0.44f * f +
                    HOLD_GLOW_PULSE_MAX * holdPulse.coerceIn(0f, 1f)),
                mistAlpha = 0.26f + 0.14f * f,
                mistLift = 0.30f + 0.45f * f,
                rayAlpha = 0.24f + 0.30f * f,
                rayReach = 1.02f + 0.22f * f,
                horizonLift = 0.30f + 0.45f * f,
                moteRate = 0f,
                moteDrift = 0f,
                frozen = true
            )
            BreathKind.INHALE, BreathKind.NATURAL, BreathKind.PULSE -> {
                // Swell: glow/rays/mist/horizon rise with fullness;
                // airflow adds the living edge mid-breath. Pulse
                // breaths (small amplitude) swell proportionally
                // less, so rapid practice never strobes the world.
                val swell = (0.35f + 0.65f * f) * (0.45f + 0.55f * amp)
                val live = abs(flow) * amp
                WorldEnvParams(
                    glow = clamp01(0.30f + 0.52f * swell + 0.10f * live),
                    mistAlpha = clamp01(0.24f + 0.20f * swell),
                    mistLift = clamp01(0.28f + 0.55f * f * (0.5f + 0.5f * amp)),
                    rayAlpha = clamp01(0.22f + 0.42f * swell + 0.12f * live),
                    rayReach = 1.00f + 0.28f * swell,
                    horizonLift = clamp01(0.28f + 0.52f * f * (0.5f + 0.5f * amp)),
                    moteRate = clamp01(0.25f + 0.75f * live),
                    moteDrift = if (flow < -0.05f) 0.8f else -1f,
                    frozen = false
                )
            }
            BreathKind.EXHALE -> {
                // Soften: brightness recedes with fullness while
                // rays lengthen as they dim — light given out to
                // the world; mist and horizon settle back down.
                val soften = 1f - f
                WorldEnvParams(
                    glow = clamp01(0.30f + 0.40f * f),
                    mistAlpha = clamp01(0.26f + 0.16f * f),
                    mistLift = clamp01(0.28f + 0.50f * f),
                    rayAlpha = clamp01(0.20f + 0.34f * f),
                    rayReach = 1.10f + 0.35f * soften,
                    horizonLift = clamp01(0.28f + 0.50f * f),
                    moteRate = clamp01(0.20f + 0.65f * abs(flow) * amp),
                    moteDrift = 1f,
                    frozen = false
                )
            }
            BreathKind.STILL -> STATIC
        }
    }

    /**
     * Chant swell 0..1 for the synth: rises on the inhale,
     * resolves on the exhale, rests steady through holds.
     * Reduced motion holds one steady level (no swell).
     */
    fun chantSwell(breath: BreathMotionState, reducedMotion: Boolean): Float {
        if (reducedMotion || breath.kind == BreathKind.STILL) return 0.45f
        val f = breath.fullness.coerceIn(0f, 1f)
        val amp = breath.amplitude.coerceIn(0f, 1f)
        return clamp01(
            when (breath.kind) {
                BreathKind.INHALE -> 0.35f + 0.60f * f * (0.5f + 0.5f * amp)
                BreathKind.EXHALE -> 0.30f + 0.45f * f
                BreathKind.HOLD_FULL -> 0.80f
                BreathKind.HOLD_EMPTY -> 0.32f
                BreathKind.NATURAL -> 0.40f + 0.35f * f
                BreathKind.PULSE -> 0.42f + 0.25f * f * amp
                BreathKind.STILL -> 0.45f
            }
        )
    }

    /**
     * Effective synth master gain. Mute and off are absolute
     * zero; level is clamped; voice ducking multiplies down;
     * the result never exceeds [MAX_GAIN].
     */
    fun effectiveGain(
        settings: WorldAmbienceSettings,
        breath: BreathMotionState,
        ducked: Boolean,
        reducedMotion: Boolean = false
    ): Float {
        if (!settings.enabled || settings.muted) return 0f
        val level = settings.level.coerceIn(0f, 1f)
        val swell = chantSwell(breath, reducedMotion)
        val duck = if (ducked) DUCK_FACTOR else 1f
        return (MAX_GAIN * level * (0.35f + 0.65f * swell) * duck)
            .coerceIn(0f, MAX_GAIN)
    }

    /**
     * Temple-bell transitions: a soft bell only where the breath
     * truly turns through a hold — never on direct in↔out flips
     * (staircase strokes, pulse cycles stay bell-free).
     */
    fun shouldBell(previous: BreathKind, next: BreathKind): Boolean = when {
        previous == next -> false
        next == BreathKind.HOLD_FULL || next == BreathKind.HOLD_EMPTY -> true
        previous == BreathKind.HOLD_FULL && next == BreathKind.EXHALE -> true
        previous == BreathKind.HOLD_EMPTY && next == BreathKind.INHALE -> true
        else -> false
    }

    /**
     * Mote budget: capped, zero when the world is frozen or the
     * surface is backgrounded/hidden (perf guard).
     */
    fun moteBudget(
        params: WorldEnvParams,
        home: Boolean,
        surfaceVisible: Boolean = true
    ): Int {
        if (!surfaceVisible || params.frozen || params.moteRate <= 0f) return 0
        val cap = if (home) MAX_MOTES_HOME else MAX_MOTES_SESSION
        return (cap * params.moteRate).toInt().coerceIn(0, cap)
    }

    private fun clamp01(v: Float) = v.coerceIn(0f, 1f)
}
