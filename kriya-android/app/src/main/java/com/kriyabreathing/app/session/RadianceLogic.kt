package com.kriyabreathing.app.session

/**
 * Radiance mapping for the golden Babaji session figure (v0.7.1,
 * Manu 2026-12-16: "add radiance emanating outside Babaji").
 *
 * Pure breath-phase → radiance parameters, unit-tested. The figure
 * itself is never painted over (Hong-Sau panel lesson): radiance
 * lives AROUND Babaji and flows outward into the scene.
 *
 *  - Inhale: radiance gathers — rays shorten and brighten near the
 *    heart, motes drift inward.
 *  - Hold: radiance rests — steady soft halo.
 *  - Exhale: radiance flows outward — rays lengthen beyond the
 *    medallion edge, motes drift outward and fade.
 *  - Reduced motion / still: one calm static radiance.
 */
data class RadianceParams(
    /** Halo glow strength behind the head, 0..1. */
    val haloAlpha: Float,
    /** Ray brightness, 0..1. */
    val rayAlpha: Float,
    /** Ray reach as a multiple of the medallion radius (1 = edge). */
    val rayReach: Float,
    /** Heart-gather glow strength, 0..1. */
    val heartAlpha: Float,
    /** Mote drift: +1 outward, -1 inward, 0 resting. */
    val moteDrift: Float,
    /** Whole-figure breathing scale (chest rise), ~1.0. */
    val figureScale: Float
)

object RadianceLogic {

    fun params(
        breath: BreathMotionState,
        running: Boolean,
        reducedMotion: Boolean
    ): RadianceParams {
        if (reducedMotion || !running || breath.kind == BreathKind.STILL) {
            return RadianceParams(
                haloAlpha = 0.45f, rayAlpha = 0.30f, rayReach = 1.15f,
                heartAlpha = 0.35f, moteDrift = 0f, figureScale = 1f
            )
        }
        val fullness = breath.fullness.coerceIn(0f, 1f)
        val amp = breath.amplitude.coerceIn(0f, 1f)
        // airflow: positive while breathing in, negative out
        // (BreathMotion convention); kind breaks ties at holds.
        val inhaling = breath.airflow > 0.05f || breath.kind == BreathKind.INHALE
        val exhaling = breath.airflow < -0.05f || breath.kind == BreathKind.EXHALE
        return when {
            inhaling -> RadianceParams(
                haloAlpha = 0.40f + 0.30f * fullness,
                rayAlpha = 0.35f + 0.25f * fullness,
                rayReach = 1.05f + 0.10f * fullness,          // gathered close
                heartAlpha = 0.45f + 0.40f * fullness,          // light gathers at the heart
                moteDrift = -0.7f,
                figureScale = 1f + 0.018f * fullness * amp
            )
            exhaling -> RadianceParams(
                haloAlpha = 0.55f + 0.25f * (1f - fullness),
                rayAlpha = 0.45f + 0.30f * (1f - fullness),
                rayReach = 1.30f + 0.35f * (1f - fullness),    // flows beyond the edge
                heartAlpha = 0.55f - 0.20f * (1f - fullness),
                moteDrift = 1f,
                figureScale = 1f + 0.018f * fullness * amp
            )
            else -> RadianceParams( // holds + natural pauses: radiance rests
                haloAlpha = 0.50f + 0.15f * fullness,
                rayAlpha = 0.38f,
                rayReach = 1.18f,
                heartAlpha = 0.40f + 0.20f * fullness,
                moteDrift = 0f,
                figureScale = 1f + 0.018f * fullness * amp
            )
        }
    }
}
