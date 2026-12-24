package com.kriyabreathing.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.kriyabreathing.app.session.BreathKind
import com.kriyabreathing.app.session.BreathMotionState
import com.kriyabreathing.app.session.WorldChanting
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * The world breathing with Babaji (v0.9.0): temple silhouettes,
 * Himalayan hills, cave arch, mist bands, light rays and motes —
 * all driven by the same [BreathMotionState] as the figure via
 * [WorldChanting.params]. Inhale swells the glow/rays and lifts
 * the mist; exhale softens and settles; holds freeze everything
 * except a subtle glow pulse; reduced motion is one still scene.
 *
 * Perf/battery guard: motes are capped ([WorldChanting.moteBudget]),
 * positions are a pure function of fullness (no per-frame particle
 * integration or allocation), and the only frame clock is the
 * hold-glow pulse, which stops with the window (frame callbacks
 * cease when backgrounded) and never runs under reduced motion.
 * No wake lock is taken here — the session's existing screen-on
 * flag is unchanged. Purely decorative: hidden from TalkBack.
 */
@Composable
fun WorldChantingEnvironment(
    breath: BreathMotionState,
    running: Boolean,
    dark: Boolean,
    modifier: Modifier = Modifier,
    home: Boolean = false,
    reducedMotionOverride: Boolean? = null
) {
    val systemReduced = rememberReducedMotion()
    val reducedMotion = reducedMotionOverride ?: systemReduced

    // Subtle hold-glow clock (~6 s, matching BreathMotion.glowAlpha).
    // Runs only while a session/home breath is live; frame callbacks
    // stop on their own when the window is backgrounded/hidden.
    var frameMs by remember { mutableStateOf(0L) }
    LaunchedEffect(running, reducedMotion) {
        if (running && !reducedMotion) {
            while (true) withFrameMillis { frameMs = it }
        }
    }
    val holdPulse = if (running && !reducedMotion)
        0.5f - 0.5f * cos(2f * PI.toFloat() * (frameMs / 1000f) / 6f) else 0f

    val params = WorldChanting.params(breath, running, reducedMotion, holdPulse)
    val moteCount = WorldChanting.moteBudget(params, home = home, surfaceVisible = running)
    // Deterministic mote seeds, allocated once — never per frame.
    val seeds = remember {
        val rnd = Random(20261224)
        List(WorldChanting.MAX_MOTES_SESSION) {
            floatArrayOf(rnd.nextFloat(), rnd.nextFloat(), rnd.nextFloat())
        }
    }
    val fullness = breath.fullness.coerceIn(0f, 1f)

    Canvas(modifier.clearAndSetSemantics { }) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val cx = w * 0.5f
        val cy = h * (if (home) 0.42f else 0.36f)
        val gold = KriyaColors.GoldStart
        val pale = Color(0xFFFFE9A8)
        val sceneAlpha = if (dark) 1f else 0.55f

        // ---- Temple/cave glow: swells on inhale, softens on exhale ----
        val glowR = w * (0.52f + 0.30f * params.glow)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    gold.copy(alpha = 0.30f * params.glow * sceneAlpha),
                    gold.copy(alpha = 0.10f * params.glow * sceneAlpha),
                    Color.Transparent
                ),
                center = Offset(cx, cy), radius = glowR
            ),
            radius = glowR, center = Offset(cx, cy)
        )

        // ---- Light rays fanning from behind Babaji ----
        val rayLen = w * 0.62f * params.rayReach
        for (i in 0 until 12) {
            // Fan across the upper half; centre rays longest.
            val frac = i / 11f
            val ang = PI.toFloat() * (0.08f + 0.84f * frac) // from +x axis, upward
            val len = rayLen * (0.55f + 0.45f * sin(PI.toFloat() * frac))
            val inner = w * 0.16f
            drawLine(
                color = pale.copy(
                    alpha = params.rayAlpha * 0.20f * sceneAlpha *
                        (0.45f + 0.55f * sin(PI.toFloat() * frac))
                ),
                start = Offset(cx + cos(ang) * inner, cy - sin(ang) * inner),
                end = Offset(cx + cos(ang) * (inner + len), cy - sin(ang) * (inner + len)),
                strokeWidth = w * 0.012f,
                cap = StrokeCap.Round
            )
        }

        // ---- Cave arch: a quiet vault over the scene ----
        val archR = w * 0.78f
        drawArc(
            color = gold.copy(alpha = 0.10f * sceneAlpha * (0.5f + 0.5f * params.glow)),
            startAngle = 180f, sweepAngle = 180f, useCenter = false,
            topLeft = Offset(cx - archR, cy - archR * 0.92f),
            size = Size(archR * 2f, archR * 1.84f),
            style = Stroke(width = w * 0.02f)
        )

        // ---- Hills + temple silhouettes: the landscape lifts ----
        val horizonY = h * (0.94f - 0.10f * params.horizonLift)
        fun hillPath(baseY: Float, amp: Float, phase: Float): Path {
            val p = Path()
            p.moveTo(0f, h)
            var x = 0f
            while (x <= w) {
                val y = baseY - amp * (0.5f + 0.5f * sin(phase + x / w * PI.toFloat() * 2.2f))
                p.lineTo(x, y)
                x += w / 24f
            }
            p.lineTo(w, h)
            p.close()
            return p
        }
        val hillFar = if (dark) Color(0xFF3A2C18) else KriyaColors.Vignette
        val hillNear = if (dark) Color(0xFF241B12) else KriyaColors.Taupe
        drawPath(
            hillPath(horizonY + h * 0.05f, h * 0.07f, 0.6f),
            color = hillFar.copy(alpha = 0.55f * sceneAlpha + 0.20f)
        )
        drawPath(
            hillPath(horizonY + h * 0.10f, h * 0.05f, 2.4f),
            color = hillNear.copy(alpha = 0.70f * sceneAlpha + 0.20f)
        )
        // Two small temple spires resting on the far hills.
        for ((fx, scale) in listOf(0.14f to 1f, 0.86f to 0.8f)) {
            val tx = w * fx
            val ty = horizonY + h * 0.045f
            val tw = w * 0.055f * scale
            val th = h * 0.11f * scale
            val spire = Path().apply {
                moveTo(tx - tw, ty)
                lineTo(tx - tw * 0.72f, ty - th * 0.45f)
                lineTo(tx - tw * 0.42f, ty - th * 0.72f)
                lineTo(tx, ty - th)
                lineTo(tx + tw * 0.42f, ty - th * 0.72f)
                lineTo(tx + tw * 0.72f, ty - th * 0.45f)
                lineTo(tx + tw, ty)
                close()
            }
            drawPath(spire, color = hillNear.copy(alpha = 0.85f * sceneAlpha + 0.15f))
            // A single lamp point in each temple, brightening with the breath.
            drawCircle(
                color = pale.copy(alpha = (0.25f + 0.55f * params.glow) * sceneAlpha),
                radius = w * 0.006f + w * 0.004f * params.glow,
                center = Offset(tx, ty - th * 0.38f)
            )
        }

        // ---- Mist bands: lift on inhale, settle on exhale, freeze on hold ----
        for (i in 0 until 3) {
            val bandY = h * (0.86f - 0.16f * params.mistLift - i * 0.09f)
            val bandW = w * (0.85f - i * 0.14f)
            val bandH = h * 0.055f
            val driftX = (fullness - 0.5f) * w * 0.05f * (if (i % 2 == 0) 1f else -1f)
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(
                            alpha = params.mistAlpha * (if (dark) 0.16f else 0.30f) *
                                (1f - i * 0.22f)
                        ),
                        Color.Transparent
                    ),
                    center = Offset(cx + driftX, bandY), radius = bandW * 0.5f
                ),
                topLeft = Offset(cx + driftX - bandW * 0.5f, bandY - bandH * 0.5f),
                size = Size(bandW, bandH)
            )
        }

        // ---- Motes: nearer the heart when full, farther when empty.
        // Position is a function of fullness, so holds freeze them
        // exactly and inhale/exhale move them in/out continuously.
        if (moteCount > 0) {
            for (i in 0 until moteCount) {
                val s = seeds[i]
                val ang = s[0] * 2f * PI.toFloat() +
                    params.moteDrift * (fullness - 0.5f) * 0.35f
                val baseR = w * (0.20f + 0.34f * s[1])
                val r = baseR * (1.12f - 0.38f * fullness)
                val mx = cx + cos(ang) * r
                val my = cy + sin(ang) * r * 0.82f - h * 0.04f * params.mistLift
                val a = (0.18f + 0.42f * params.moteRate) * sceneAlpha * (0.5f + 0.5f * s[2])
                drawCircle(
                    color = gold.copy(alpha = a * 0.35f),
                    radius = w * 0.008f, center = Offset(mx, my)
                )
                drawCircle(
                    color = pale.copy(alpha = a),
                    radius = w * 0.0032f, center = Offset(mx, my)
                )
            }
        }
    }
}

/** Breath state for the Breathe-home idle hero (12 s cycle, v0.8.2 tempo). */
fun idleWorldBreath(frameMs: Long): BreathMotionState {
    val cycle = 12_000L
    val t = ((frameMs % cycle) + cycle) % cycle
    val inhale = t < 6_000L
    val p = if (inhale) t / 6_000f else (t - 6_000L) / 6_000f
    val eased = p * p * (3f - 2f * p)
    val curve = if (inhale) eased else 1f - eased
    return BreathMotionState(
        fullness = 0.22f + curve * 0.26f,
        airflow = (if (inhale) 1f else -1f) * sin(PI.toFloat() * p),
        amplitude = 0.55f,
        kind = if (inhale) BreathKind.INHALE else BreathKind.EXHALE
    )
}
