package com.kriyabreathing.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kriyabreathing.app.data.Anchors
import com.kriyabreathing.app.data.Artwork
import com.kriyabreathing.app.data.FigureMode
import com.kriyabreathing.app.data.MotionFamily
import com.kriyabreathing.app.data.TechniqueVisual
import com.kriyabreathing.app.data.anchorsFor
import com.kriyabreathing.app.session.BreathKind
import com.kriyabreathing.app.session.BreathMotion
import com.kriyabreathing.app.session.BreathMotionState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private class AirParticle(
    var x: Float, var y: Float, var vx: Float, var vy: Float,
    var life: Float, var maxLife: Float, var size: Float,
    val inward: Boolean
)

/** Subtle warm grade so the medallion reads golden in the Dark Temple.
 *  Presentation only — Babaji's face and artwork are unaltered. */
private val WarmGoldGrade = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            1.07f, 0.02f, 0f, 0f, 4f,
            0.01f, 1.03f, 0f, 0f, 2f,
            0f, 0.01f, 0.93f, 0f, -2f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

/**
 * v0.3.0 — Babaji breathes with you (replaces the Liquid Gold fill).
 *
 * The uploaded medallion figure itself breathes, phase-locked to the
 * session clock via [BreathMotionState]:
 *  - on the inhale his chest rises — the figure expands gently
 *    (scaleY leads, shoulders lift, slight upward drift) and the heart
 *    glow brightens and widens inside his chest;
 *  - on the hold he rests full and still, with a tiny settle;
 *  - on the exhale he slowly softens back down;
 *  - the air is visible: fine golden motes stream in toward his face
 *    as he breathes in, and drift out and down as he breathes out;
 *  - the golden aura and ring breathe with him.
 *
 * The rising gold fill is gone; at most a whisper of spine light
 * appears near a completely full breath. Reduced-motion: no scale, no
 * particles — the aura and chest glow still follow the breath gently.
 */
/**
 * v0.8.0 session figure. [FigureMode.CROSSFADE] techniques blend
 * the inhale master over the exhale master with alpha = eased
 * fullness; [FigureMode.POSE] techniques show their pose render
 * with a gentle fullness-driven scale (1.0→1.02) and glow. Holds
 * freeze fullness (BreathMotion), so only the glow pulses.
 * Reduced motion: still hero/pose, no scale, no motes, steady glow.
 * The aura, heart glow and air motes of v0.3.0 are kept.
 */
@Composable
fun SessionFigure(
    visual: TechniqueVisual,
    breath: BreathMotionState,
    pulse: Float,
    pulseActive: Boolean,
    running: Boolean,
    modifier: Modifier = Modifier,
    onDark: Boolean = false
) {
    val artwork = visual.artwork
    val anchors = anchorsFor(artwork)
    val reducedMotion = rememberReducedMotion()
    val aspect = artwork.aspect
    val isPulse = breath.kind == BreathKind.PULSE

    // The breath settles on a spring — organic lag, never mechanical.
    // Pulse (F4) and staircase (F3) track tighter / critically damped
    // so steps and pumps stay truthful instead of smoothing to a sine.
    val fullness by animateFloatAsState(
        targetValue = breath.fullness,
        animationSpec = when {
            reducedMotion -> spring(stiffness = 4000f)
            isPulse || visual.family == MotionFamily.F4_PUMP ->
                spring(dampingRatio = 0.9f, stiffness = 260f)
            visual.family == MotionFamily.F3_STAIRCASE ->
                spring(dampingRatio = 1f, stiffness = 180f)
            // v0.8.2: slower, smoother settle for slow breaths.
            else -> spring(dampingRatio = 0.92f, stiffness = 38f)
        },
        label = "breathFullness"
    )
    val airflow by animateFloatAsState(
        targetValue = breath.airflow,
        animationSpec = if (isPulse) spring(dampingRatio = 0.9f, stiffness = 260f)
        else spring(dampingRatio = 0.92f, stiffness = 45f),
        label = "breathAirflow"
    )

    var frameMs by remember { mutableStateOf(0L) }
    LaunchedEffect(running, reducedMotion) {
        if (running && !reducedMotion) {
            while (true) withFrameMillis { frameMs = it }
        }
    }
    val tSec = frameMs / 1000f

    // v0.8.0: one subtle scale for every mode, 1.0 → 1.02 with
    // fullness (still emblems and reduced motion never scale).
    val figureScale = if (visual.mode == FigureMode.STILL_EMBLEM) 1f
    else BreathMotion.figureScale(fullness, reducedMotion)
    val scaleX = figureScale
    val scaleY = figureScale
    val peak = ((fullness - 0.8f) / 0.2f).coerceIn(0f, 1f)
    // Hold glow pulse: ~6 s cycle, only while running a hold.
    val holdPulse = if (running && !reducedMotion)
        0.5f - 0.5f * cos(2f * PI.toFloat() * tSec / 6f) else 0f
    val glow = BreathMotion.glowAlpha(fullness, breath.kind, holdPulse, reducedMotion)

    // v0.8.2 fit: the figure box is the largest aspect-true box
    // that fits BOTH the width and the height on offer, centred —
    // a square render can no longer overflow a short session
    // area and clip Babaji's head or seat off the grid.
    BoxWithConstraints(
        modifier = modifier.semantics {
            contentDescription = breathDescription(breath.kind)
        },
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        val boxWidth = minOf(maxWidth, maxHeight * aspect)
        Box(Modifier.size(boxWidth, boxWidth / aspect)) {
        // ---- Golden aura + mandala ring: the bloom breathes with him ----
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width * anchors.heart.first
            val cy = size.height * anchors.heart.second
            val baseR = size.width * 0.34f
            val rotation = if (reducedMotion) 0f else (tSec * 2f) % 360f
            rotate(rotation, Offset(cx, cy)) {
                for (i in 0 until 12) {
                    rotate(i * 30f, Offset(cx, cy)) {
                        drawLine(
                            color = KriyaColors.GoldStart.copy(alpha = if (onDark) 0.10f else 0.06f),
                            start = Offset(cx, cy - baseR * 1.32f),
                            end = Offset(cx, cy - baseR * 1.48f),
                            strokeWidth = 2f
                        )
                    }
                }
            }
            for (i in 0..2) {
                val r = baseR * (1f + i * 0.22f) * (1f + 0.05f * fullness)
                drawCircle(
                    color = KriyaColors.GoldEnd.copy(alpha = 0.04f + 0.09f * fullness),
                    radius = r, center = Offset(cx, cy),
                    style = Stroke(width = 1.5f + i)
                )
            }
            val bloomR = baseR * (1.45f + 0.22f * fullness)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        KriyaColors.GoldStart.copy(
                            alpha = (if (onDark) 0.34f else 0.20f) * (0.35f + 0.65f * fullness)
                        ),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy), radius = bloomR
                ),
                radius = bloomR, center = Offset(cx, cy)
            )
        }

        // ---- The breathing figure ----
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                this.scaleX = scaleX; this.scaleY = scaleY
                translationY = if (reducedMotion) 0f else -size.height * 0.014f * fullness
                transformOrigin = TransformOrigin(0.5f, 0.80f)
            }
        ) {
            when {
                visual.mode == FigureMode.CROSSFADE && !reducedMotion -> {
                    // Exhale master underneath, inhale master fading
                    // in with eased fullness — Babaji himself fills.
                    Image(
                        painter = painterResource(Artwork.BABAJI_EXHALE.artRes),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                        colorFilter = WarmGoldGrade
                    )
                    Image(
                        painter = painterResource(Artwork.BABAJI_INHALE.artRes),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            alpha = BreathMotion.crossfadeAlpha(fullness)
                        },
                        contentScale = ContentScale.Fit,
                        colorFilter = WarmGoldGrade
                    )
                }
                else -> Image(
                    // Pose render, still emblem, or the hero still
                    // under reduced motion (no crossfade animation).
                    painter = painterResource(artwork.artRes),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit,
                    colorFilter = WarmGoldGrade
                )
            }

            // Chest glow + peak spine whisper, clipped inside his silhouette.
            Box(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width; val h = size.height
                    val hx = w * anchors.heart.first
                    val hy = h * anchors.heart.second
                    // Shoulder sheen: a broad soft light across the upper chest.
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFE9A8).copy(alpha = 0.16f * glow),
                                Color.Transparent
                            ),
                            center = Offset(hx, hy - h * 0.05f), radius = w * 0.30f
                        ),
                        radius = w * 0.30f, center = Offset(hx, hy - h * 0.05f)
                    )
                    // Heart glow: brightens and widens as the chest fills.
                    val heartR = w * (0.14f + 0.10f * fullness)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFF3C4).copy(
                                    alpha = (if (onDark) 0.55f else 0.40f) * glow
                                ),
                                Color.Transparent
                            ),
                            center = Offset(hx, hy), radius = heartR
                        ),
                        radius = heartR, center = Offset(hx, hy)
                    )
                    // Spine whisper — only near a completely full breath.
                    if (peak > 0f) {
                        val crownY = h * anchors.crown.second
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color(0xFFFFE9A8).copy(alpha = 0.16f * peak)),
                                startY = crownY, endY = hy
                            ),
                            topLeft = Offset(hx - w * 0.025f, crownY),
                            size = Size(w * 0.05f, hy - crownY)
                        )
                    }
                    // Navel pulse glow for pulse techniques (Sat Kriya / Breath of Fire).
                    if (pulseActive) {
                        val nx = w * anchors.navel.first
                        val ny = h * anchors.navel.second
                        val pr = w * (0.045f + 0.035f * sin(pulse * PI * 2).toFloat())
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(KriyaColors.GoldStart.copy(alpha = 0.7f), Color.Transparent),
                                center = Offset(nx, ny), radius = pr * 2f
                            ),
                            radius = pr * 2f, center = Offset(nx, ny)
                        )
                    }
                }
                val context = LocalContext.current
                val maskBitmap = remember(artwork.maskRes) {
                    // v0.8.0 square renders have no silhouette mask;
                    // their soft glow is drawn unclipped instead.
                    artwork.maskRes?.let { res ->
                        android.graphics.BitmapFactory.decodeResource(context.resources, res)?.asImageBitmap()
                    }
                }
                if (maskBitmap != null) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawImage(
                            image = maskBitmap,
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                            blendMode = BlendMode.DstIn
                        )
                    }
                }
            }

            // Golden ring (medallion) + soft crown glow at the peak of the breath.
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width; val h = size.height
                if (artwork == Artwork.FRONT) {
                    val c = Offset(w * 0.5f, h * 0.5f)
                    drawCircle(
                        color = KriyaColors.GoldStart.copy(alpha = 0.08f + 0.14f * fullness),
                        radius = w * 0.488f, center = c,
                        style = Stroke(width = w * 0.018f)
                    )
                    drawCircle(
                        color = Color(0xFFFFE9A8).copy(alpha = 0.30f + 0.40f * fullness),
                        radius = w * 0.472f, center = c,
                        style = Stroke(width = 2.5f)
                    )
                }
                if (peak > 0f) {
                    val cx = w * anchors.crown.first
                    val cy = h * anchors.crown.second
                    val r = w * 0.15f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFF3C4).copy(alpha = 0.30f * peak), Color.Transparent),
                            center = Offset(cx, cy), radius = r
                        ),
                        radius = r, center = Offset(cx, cy)
                    )
                }
            }
        }

        // ---- The air itself: motes in on the inhale, out on the exhale ----
        if (!reducedMotion && visual.mode != FigureMode.STILL_EMBLEM) {
            AirParticles(anchors, airflow, breath.amplitude, running, frameMs, onDark)
        }
        }
    }
}

private fun breathDescription(kind: BreathKind): String = when (kind) {
    BreathKind.INHALE -> "Babaji breathing in — breathe with him"
    BreathKind.EXHALE -> "Babaji breathing out — breathe with him"
    BreathKind.HOLD_FULL -> "Babaji resting, breath held full"
    BreathKind.HOLD_EMPTY -> "Babaji resting, breath released"
    BreathKind.NATURAL -> "Babaji breathing naturally"
    BreathKind.PULSE -> "Babaji breathing in rhythm"
    BreathKind.STILL -> "Babaji in stillness"
}

@Composable
private fun AirParticles(
    anchors: Anchors,
    airflow: Float,
    amplitude: Float,
    running: Boolean,
    frameMs: Long,
    onDark: Boolean
) {
    val particles = remember { mutableListOf<AirParticle>() }
    var lastMs by remember { mutableStateOf(0L) }
    var spawnAcc by remember { mutableStateOf(0f) }

    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height
        val nose = Offset(w * anchors.nose.first, h * anchors.nose.second)

        if (running) {
            val dt = if (lastMs == 0L) 0.016f
            else ((frameMs - lastMs) / 1000f).coerceIn(0.001f, 0.05f)
            lastMs = frameMs

            // Spawn by airflow: in toward the face, out away from it,
            // a sparse ambient drift while the breath rests.
            val rate = when {
                airflow > 0.12f -> 20f * airflow * amplitude + 3f
                airflow < -0.12f -> 17f * (-airflow) * amplitude + 2f
                else -> 1.8f
            }
            spawnAcc += rate * dt
            while (spawnAcc >= 1f) {
                spawnAcc -= 1f
                if (particles.size >= 85) continue
                when {
                    airflow > 0.12f -> {
                        val ang = Random.nextFloat() * 2f * PI.toFloat()
                        val r = w * (0.30f + Random.nextFloat() * 0.20f)
                        val sx = nose.x + cos(ang) * r
                        val sy = nose.y + sin(ang) * r * 0.8f - h * 0.02f
                        val dx = nose.x - sx; val dy = nose.y - sy
                        val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
                        val speed = w * (0.07f + Random.nextFloat() * 0.05f)
                        val swirl = w * 0.015f
                        particles += AirParticle(
                            x = sx, y = sy,
                            vx = dx / len * speed - dy / len * swirl,
                            vy = dy / len * speed + dx / len * swirl,
                            life = 0f, maxLife = 2.4f,
                            size = w * (0.0035f + Random.nextFloat() * 0.004f),
                            inward = true
                        )
                    }
                    airflow < -0.12f -> {
                        val a = (Random.nextFloat() - 0.5f) * 2.2f // fan below the face
                        val speed = w * (0.035f + Random.nextFloat() * 0.04f)
                        particles += AirParticle(
                            x = nose.x + (Random.nextFloat() - 0.5f) * w * 0.03f,
                            y = nose.y + (Random.nextFloat() - 0.5f) * h * 0.02f,
                            vx = sin(a) * speed,
                            vy = cos(a) * speed * 0.7f + w * 0.008f,
                            life = 0f, maxLife = 1.6f + Random.nextFloat() * 1.0f,
                            size = w * (0.0035f + Random.nextFloat() * 0.004f),
                            inward = false
                        )
                    }
                    else -> {
                        particles += AirParticle(
                            x = w * (0.2f + Random.nextFloat() * 0.6f),
                            y = h * (0.3f + Random.nextFloat() * 0.5f),
                            vx = (Random.nextFloat() - 0.5f) * w * 0.006f,
                            vy = -w * (0.006f + Random.nextFloat() * 0.008f),
                            life = 0f, maxLife = 3.5f + Random.nextFloat() * 2f,
                            size = w * (0.003f + Random.nextFloat() * 0.003f),
                            inward = false
                        )
                    }
                }
            }

            // Integrate.
            val it = particles.iterator()
            while (it.hasNext()) {
                val p = it.next()
                p.life += dt
                if (p.inward) {
                    val dx = nose.x - p.x; val dy = nose.y - p.y
                    val dist = sqrt(dx * dx + dy * dy)
                    if (dist < w * 0.025f || p.life >= p.maxLife) { it.remove(); continue }
                    p.vx += dx / dist * w * 0.05f * dt
                    p.vy += dy / dist * w * 0.05f * dt
                } else {
                    if (p.life >= p.maxLife) { it.remove(); continue }
                    p.vy += w * 0.012f * dt          // exhaled air settles downward
                    p.vx *= (1f - 0.4f * dt)
                }
                p.x += p.vx * dt
                p.y += p.vy * dt
            }
        } else {
            lastMs = frameMs
        }

        // Draw (also while paused, so the air hangs still rather than vanishing).
        for (p in particles) {
            val fade = sin(PI.toFloat() * (p.life / p.maxLife).coerceIn(0f, 1f))
            val alpha = (if (onDark) 0.5f else 0.38f) * fade
            if (alpha <= 0.01f) continue
            drawCircle(
                color = KriyaColors.GoldStart.copy(alpha = alpha * 0.35f),
                radius = p.size * 2.6f, center = Offset(p.x, p.y),
                blendMode = if (onDark) BlendMode.Plus else BlendMode.SrcOver
            )
            drawCircle(
                color = Color(0xFFFFE9A8).copy(alpha = alpha),
                radius = p.size, center = Offset(p.x, p.y),
                blendMode = if (onDark) BlendMode.Plus else BlendMode.SrcOver
            )
        }
    }
}


/** Pose-figure wrapper kept for callers that only have an [Artwork]. */
@Composable
fun BreathingFigure(
    artwork: Artwork,
    breath: BreathMotionState,
    pulse: Float,
    pulseActive: Boolean,
    running: Boolean,
    modifier: Modifier = Modifier,
    onDark: Boolean = false
) = SessionFigure(
    visual = TechniqueVisual(artwork, FigureMode.POSE, MotionFamily.F1_SLOW),
    breath = breath, pulse = pulse, pulseActive = pulseActive,
    running = running, modifier = modifier, onDark = onDark
)

/**
 * Breathe-home hero (v0.8.0): the inhale/exhale pair crossfading
 * at idle pace (6 s in, 6 s out via [BreathMotion.idle]) inside a
 * gold-ringed circle, scale 1.0→1.02, glow following fullness.
 * Reduced motion: the hero still, no animation at all.
 */
@Composable
fun IdleCrossfadeHero(sizeDp: Int = 220, modifier: Modifier = Modifier) {
    val reducedMotion = rememberReducedMotion()
    var frameMs by remember { mutableStateOf(0L) }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            while (true) withFrameMillis { frameMs = it }
        }
    }
    val idle = BreathMotion.idle(frameMs)
    // Idle fullness swings 0.22..0.48 over the 12 s cycle
    // (5 breaths/min). v0.8.2: map it to a partial crossfade
    // (0.2..0.8) instead of a full swing — Babaji breathes
    // gently, the picture never fully swaps.
    val curve = 0.2f + 0.6f * ((idle.fullness - 0.22f) / 0.26f).coerceIn(0f, 1f)
    val scale = BreathMotion.figureScale(curve, reducedMotion)
    val glow = BreathMotion.glowAlpha(curve, BreathKind.NATURAL, reducedMotion = reducedMotion)

    Box(modifier.size(sizeDp.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
        // v0.9.0: the world breathes around the home hero too —
        // temple, mist and rays on the same 12 s idle cycle
        // (visual only at home; chanting sound lives in session,
        // where a tap has given audio its gesture).
        WorldChantingEnvironment(
            breath = idleWorldBreath(frameMs),
            running = !reducedMotion,
            dark = false,
            modifier = Modifier.size((sizeDp * 1.7f).dp),
            home = true,
            reducedMotionOverride = reducedMotion
        )
        Canvas(Modifier.size((sizeDp * 1.45f).dp)) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        KriyaColors.GoldStart.copy(alpha = 0.34f * glow),
                        KriyaColors.GoldStart.copy(alpha = 0.12f * glow),
                        Color.Transparent
                    ),
                    center = center, radius = size.minDimension / 2f
                ),
                radius = size.minDimension / 2f, center = center
            )
        }
        Box(
            Modifier.size(sizeDp.dp)
                .graphicsLayer {
                    scaleX = scale; scaleY = scale
                    transformOrigin = TransformOrigin(0.5f, 0.8f)
                }
                .clip(CircleShape)
                .border(2.dp, KriyaColors.GoldIcon, CircleShape)
                .semantics { contentDescription = "Kriyaba, breathing gently" }
        ) {
            if (reducedMotion) {
                Image(
                    painter = painterResource(Artwork.BABAJI_HERO.artRes),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alignment = androidx.compose.ui.BiasAlignment(0f, -0.55f)
                )
            } else {
                Image(
                    painter = painterResource(Artwork.BABAJI_EXHALE.artRes),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alignment = androidx.compose.ui.BiasAlignment(0f, -0.55f)
                )
                Image(
                    painter = painterResource(Artwork.BABAJI_INHALE.artRes),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        alpha = BreathMotion.crossfadeAlpha(curve)
                    },
                    contentScale = ContentScale.Crop,
                    alignment = androidx.compose.ui.BiasAlignment(0f, -0.55f)
                )
            }
        }
    }
}
