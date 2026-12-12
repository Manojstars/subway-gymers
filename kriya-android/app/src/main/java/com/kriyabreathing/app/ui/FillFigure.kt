package com.kriyabreathing.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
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
import com.kriyabreathing.app.data.Anchors
import com.kriyabreathing.app.data.Artwork
import com.kriyabreathing.app.data.anchorsFor
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private class Particle(
    var x: Float, var y: Float, var vx: Float, var vy: Float,
    var life: Float, var maxLife: Float, var size: Float
)

/**
 * Liquid Gold 2.0 (J1#3): the gold inside Kriyaba's body is alive —
 *  - a sine-wave meniscus that sloshes gently with the breath,
 *  - a slow shimmer band travelling inside the gold,
 *  - crown rays at high fill, soft additive particles,
 *  - a slow mandala ring behind the figure, breath scale on a spring.
 * Everything stays clipped by the figure's own silhouette mask.
 * Reduced-motion: static fill, flat surface, no particles (Master Prompt §4).
 */
@Composable
fun FillFigure(
    artwork: Artwork,
    fill: Float,
    pulse: Float,
    pulseActive: Boolean,
    running: Boolean,
    modifier: Modifier = Modifier,
    onDark: Boolean = false
) {
    val anchors = anchorsFor(artwork)
    val reducedMotion = rememberReducedMotion()
    val aspect = if (artwork == Artwork.FRONT) 1f else 1000f / 2000f

    // Breath scale settles on a spring instead of tracking linearly.
    val animatedFill by animateFloatAsState(
        targetValue = fill,
        animationSpec = if (reducedMotion) spring(stiffness = 4000f) else spring(dampingRatio = 0.82f, stiffness = 90f),
        label = "liquidGoldFill"
    )
    val shownFill = if (reducedMotion) fill else animatedFill
    val boundaryY = anchors.fillBase - shownFill * (anchors.fillBase - anchors.fillTop)
    val breathScale = 1f + 0.03f * shownFill

    var frameMs by remember { mutableStateOf(0L) }
    LaunchedEffect(running, reducedMotion) {
        if (running && !reducedMotion) {
            while (true) withFrameMillis { frameMs = it }
        }
    }
    val tSec = frameMs / 1000f

    Box(
        modifier = modifier.aspectRatio(aspect).semantics {
            contentDescription = "Kriyaba, golden light filled to ${(shownFill * 100).toInt()} percent"
        }
    ) {
        // ---- Mandala ring + aura behind the figure ----
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width * anchors.heart.first
            val cy = size.height * anchors.heart.second
            val baseR = size.width * 0.34f
            // Slow rotating mandala ring at 3% opacity (static if reduced-motion).
            val rotation = if (reducedMotion) 0f else (tSec * 4f) % 360f
            rotate(rotation, Offset(cx, cy)) {
                for (i in 0 until 12) {
                    val angle = i * 30f
                    rotate(angle, Offset(cx, cy)) {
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
                val r = baseR * (1f + i * 0.22f) * (1f + 0.03f * shownFill)
                drawCircle(
                    color = KriyaColors.GoldEnd.copy(alpha = 0.05f + 0.10f * shownFill),
                    radius = r, center = Offset(cx, cy),
                    style = Stroke(width = 1.5f + i)
                )
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(KriyaColors.GoldStart.copy(alpha = (if (onDark) 0.34f else 0.20f) * shownFill), Color.Transparent),
                    center = Offset(cx, cy), radius = baseR * 1.6f
                ),
                radius = baseR * 1.6f, center = Offset(cx, cy)
            )
        }

        Box(
            Modifier.fillMaxSize().graphicsLayer {
                scaleX = breathScale; scaleY = breathScale
                transformOrigin = TransformOrigin(0.5f, 0.72f)
            }
        ) {
            Image(
                painter = painterResource(artwork.artRes),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds
            )

            // Masked liquid-gold layer (offscreen + DstIn silhouette clip).
            Box(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width; val h = size.height
                    val surfaceY = h * boundaryY
                    val bottomY = h * anchors.fillBase
                    if (bottomY > surfaceY + 1f) {
                        // Liquid body: sine meniscus surface, sloshing with breath phase.
                        val amp = if (reducedMotion) 0f else h * 0.006f * (0.5f + shownFill)
                        val wavePhase = tSec * 2.2f + shownFill * 3f
                        val path = Path().apply {
                            moveTo(0f, bottomY)
                            lineTo(0f, surfaceY)
                            val steps = 24
                            for (i in 0..steps) {
                                val x = w * i / steps
                                val y = surfaceY + amp * sin(wavePhase + x / w * PI.toFloat() * 2.4f)
                                lineTo(x, y)
                            }
                            lineTo(w, bottomY)
                            close()
                        }
                        drawPath(
                            path = path,
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xE6FFE9A8), Color(0xE6F2C230), Color(0xE6DEAD2D)),
                                startY = surfaceY, endY = bottomY
                            )
                        )
                        // Shimmer band travelling slowly inside the gold.
                        if (!reducedMotion) {
                            val shimmerY = surfaceY + (bottomY - surfaceY) * (0.5f + 0.35f * sin(tSec * 0.7f))
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color(0x59FFF6D8), Color.Transparent),
                                    startY = shimmerY - h * 0.05f, endY = shimmerY + h * 0.05f
                                ),
                                topLeft = Offset(0f, shimmerY - h * 0.05f),
                                size = androidx.compose.ui.geometry.Size(w, h * 0.10f)
                            )
                        }
                        // Bright meniscus line riding the wave.
                        val linePath = Path().apply {
                            val steps = 24
                            for (i in 0..steps) {
                                val x = w * i / steps
                                val y = surfaceY + amp * sin(wavePhase + x / w * PI.toFloat() * 2.4f)
                                if (i == 0) moveTo(x, y) else lineTo(x, y)
                            }
                        }
                        drawPath(linePath, Color(0xF2FFF6D8), style = Stroke(width = 3f))
                    }
                }
                val context = LocalContext.current
                val maskBitmap = remember(artwork.maskRes) {
                    android.graphics.BitmapFactory.decodeResource(context.resources, artwork.maskRes)?.asImageBitmap()
                }
                Canvas(Modifier.fillMaxSize()) {
                    if (maskBitmap != null) {
                        drawImage(
                            image = maskBitmap,
                            dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                            blendMode = BlendMode.DstIn
                        )
                    }
                }
            }

            // Crown glow + rays at high fill; navel glow in pulse techniques.
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width * anchors.crown.first
                val cy = size.height * anchors.crown.second
                val r = size.width * 0.17f
                val a = ((shownFill - 0.55f).coerceAtLeast(0f) / 0.45f)
                if (a > 0f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFF3C4).copy(alpha = 0.55f * a), Color.Transparent),
                            center = Offset(cx, cy), radius = r
                        ),
                        radius = r, center = Offset(cx, cy)
                    )
                    // Crown rays: short golden spokes fanning upward.
                    val rayLen = size.width * 0.10f * a
                    for (i in -3..3) {
                        val angle = (-90f + i * 16f) * PI.toFloat() / 180f
                        drawLine(
                            color = Color(0xFFFFE9A8).copy(alpha = 0.5f * a),
                            start = Offset(cx + kotlin.math.cos(angle) * r * 0.35f, cy + sin(angle) * r * 0.35f),
                            end = Offset(cx + kotlin.math.cos(angle) * (r * 0.35f + rayLen), cy + sin(angle) * (r * 0.35f + rayLen)),
                            strokeWidth = 2.2f
                        )
                    }
                }
                if (pulseActive) {
                    val nx = size.width * anchors.navel.first
                    val ny = size.height * anchors.navel.second
                    val pr = size.width * (0.045f + 0.035f * sin(pulse * PI * 2).toFloat())
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(KriyaColors.GoldStart.copy(alpha = 0.75f), Color.Transparent),
                            center = Offset(nx, ny), radius = pr * 2f
                        ),
                        radius = pr * 2f, center = Offset(nx, ny)
                    )
                }
            }
        }

        if (!reducedMotion) ParticleLayer(anchors, shownFill, running, onDark)
    }
}

@Composable
private fun ParticleLayer(anchors: Anchors, fill: Float, running: Boolean, onDark: Boolean) {
    val particles = remember { mutableListOf<Particle>() }
    var frame by remember { mutableStateOf(0L) }
    var prevFill by remember { mutableStateOf(0f) }
    LaunchedEffect(running) {
        if (running) while (true) withFrameMillis { frame = it }
    }
    Canvas(Modifier.fillMaxSize()) {
        if (!running) return@Canvas
        val w = size.width; val h = size.height
        val rising = fill > prevFill + 0.0004f
        prevFill = fill
        val spawnChance = if (rising) 0.55f else 0.10f
        if (particles.size < 90 && Random.nextFloat() < spawnChance) {
            val fromCrown = fill > 0.72f && Random.nextFloat() < 0.45f
            val anchor = if (fromCrown) anchors.crown else if (Random.nextBoolean()) anchors.navel else anchors.heart
            particles += Particle(
                x = w * anchor.first + Random.nextFloat() * 14f - 7f,
                y = h * anchor.second,
                vx = Random.nextFloat() * 0.14f - 0.07f,
                vy = -(0.25f + Random.nextFloat() * 0.5f) * (if (rising) 1.25f else 0.8f),
                life = 0f, maxLife = 90f + Random.nextFloat() * 90f,
                size = 1.2f + Random.nextFloat() * 2.4f
            )
        }
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life += 1f
            if (p.life >= p.maxLife || p.y < -6f) { it.remove(); continue }
            p.x += p.vx + sin((p.life + p.size * 20f) * 0.05f) * 0.12f
            p.y += p.vy
            val fade = 1f - p.life / p.maxLife
            val radius = p.size * (0.6f + 0.4f * fade)
            // Soft additive glow: halo + bright core.
            drawCircle(
                color = KriyaColors.GoldStart.copy(alpha = (if (onDark) 0.20f else 0.12f) * fade),
                radius = radius * 2.6f, center = Offset(p.x, p.y), blendMode = BlendMode.Plus
            )
            drawCircle(
                color = Color(0xFFFFE9A8).copy(alpha = 0.75f * fade),
                radius = radius, center = Offset(p.x, p.y), blendMode = BlendMode.Plus
            )
        }
        @Suppress("UNUSED_EXPRESSION") frame
    }
}
