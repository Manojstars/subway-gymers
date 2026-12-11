package com.kriyabreathing.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.kriyabreathing.app.data.Artwork
import com.kriyabreathing.app.data.anchorsFor
import kotlin.math.sin
import kotlin.random.Random

private class Particle(
    var x: Float, var y: Float,
    var vx: Float, var vy: Float,
    var life: Float, var maxLife: Float,
    var size: Float
)

/**
 * Guiding Module v2's figure: the PREMIUM artwork, alive.
 *
 *  - a true gold FILL: a liquid-gold gradient drawn into an offscreen layer
 *    and clipped by the figure's own silhouette mask (BlendMode.DstIn) —
 *    the gold rises *inside* Babaji's body on the inhale and drains on the
 *    exhale. It is a masked layer, never a whole-image crossfade.
 *  - a gentle breathing scale (1.00 → 1.03) driven by the same fill value;
 *  - aura rings + crown glow whose intensity follows the fill;
 *  - canvas particles born at the navel / heart / crown anchor points,
 *    emitted faster while the breath (and the fill) is rising.
 */
@Composable
fun FillFigure(
    artwork: Artwork,
    fill: Float,
    pulse: Float,
    pulseActive: Boolean,
    running: Boolean,
    modifier: Modifier = Modifier
) {
    val anchors = anchorsFor(artwork)
    val aspect = when (artwork) {
        // FRONT is Manu's square medallion artwork (2026-12-11).
        Artwork.FRONT -> 1f
        else -> 1000f / 2000f
    }
    val boundaryY = anchors.fillBase - fill * (anchors.fillBase - anchors.fillTop)
    val breathScale = 1f + 0.03f * fill

    Box(modifier = modifier.aspectRatio(aspect)) {

        // ---- Aura rings behind the figure, intensity follows the fill ----
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width * anchors.heart.first
            val cy = size.height * anchors.heart.second
            val baseR = size.width * 0.34f
            for (i in 0..2) {
                val r = baseR * (1f + i * 0.22f) * (1f + 0.03f * fill)
                drawCircle(
                    color = KriyaColors.GoldEnd.copy(alpha = 0.05f + 0.10f * fill),
                    radius = r, center = Offset(cx, cy),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f + i)
                )
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        KriyaColors.GoldStart.copy(alpha = 0.20f * fill),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy), radius = baseR * 1.5f
                ),
                radius = baseR * 1.5f, center = Offset(cx, cy)
            )
        }

        // ---- The artwork + masked gold fill, breathing together ----
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = breathScale
                    scaleY = breathScale
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.72f)
                }
        ) {
            Image(
                painter = painterResource(artwork.artRes),
                contentDescription = "Kriyaba, the golden teacher",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds
            )

            // Masked gold fill layer (offscreen compositing: gradient + surface
            // line first, then the silhouette mask with DstIn keeps only the
            // gold that falls inside the figure).
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            ) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight((1f - boundaryY).coerceIn(0f, 1f))
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xE6FFE9A8),
                                    Color(0xE6F2C230),
                                    Color(0xE6DEAD2D)
                                )
                            )
                        )
                ) {
                    // Bright surface line riding the top of the fill.
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.TopCenter)
                            .background(Color(0xF2FFF6D8))
                    )
                }
                // Mask via Canvas drawImage: Image() has no blendMode,
                // BitmapPainter.image is private, and the composable
                // imageResource() does not resolve in this Compose
                // version — so decode the mask with BitmapFactory,
                // which has no Compose-version dependency.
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

            // Crown glow — blooms as the fill nears its peak.
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width * anchors.crown.first
                val cy = size.height * anchors.crown.second
                val r = size.width * 0.17f
                val a = (fill - 0.55f).coerceAtLeast(0f) / 0.45f
                if (a > 0f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFF3C4).copy(alpha = 0.55f * a),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy), radius = r
                        ),
                        radius = r, center = Offset(cx, cy)
                    )
                }
                // Navel glow — pulses with the rhythm in pulse techniques.
                if (pulseActive) {
                    val nx = size.width * anchors.navel.first
                    val ny = size.height * anchors.navel.second
                    val pr = size.width * (0.045f + 0.035f * sin(pulse * Math.PI * 2).toFloat())
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                KriyaColors.GoldStart.copy(alpha = 0.75f),
                                Color.Transparent
                            ),
                            center = Offset(nx, ny), radius = pr * 2f
                        ),
                        radius = pr * 2f, center = Offset(nx, ny)
                    )
                }
            }
        }

        // ---- Particles, born at the body's anchor points ----
        ParticleLayer(anchors, fill, running)
    }
}

@Composable
private fun ParticleLayer(
    anchors: com.kriyabreathing.app.data.Anchors,
    fill: Float,
    running: Boolean
) {
    val particles = remember { mutableListOf<Particle>() }
    var frame by remember { mutableStateOf(0L) }
    var prevFill by remember { mutableStateOf(0f) }

    LaunchedEffect(running) {
        if (running) {
            while (true) withFrameMillis { frame = it }
        }
    }

    Canvas(Modifier.fillMaxSize()) {
        if (!running) return@Canvas
        val w = size.width
        val h = size.height
        val rising = fill > prevFill + 0.0004f
        prevFill = fill

        // Spawn: while the breath rises, motes stream from navel → heart;
        // near fullness they shed from the crown.
        val spawnChance = if (rising) 0.55f else 0.10f
        if (particles.size < 90 && Random.nextFloat() < spawnChance) {
            val fromCrown = fill > 0.72f && Random.nextFloat() < 0.45f
            val anchor = if (fromCrown) anchors.crown
            else if (Random.nextBoolean()) anchors.navel else anchors.heart
            particles += Particle(
                x = w * anchor.first + Random.nextFloat() * 14f - 7f,
                y = h * anchor.second,
                vx = Random.nextFloat() * 0.14f - 0.07f,
                vy = -(0.25f + Random.nextFloat() * 0.5f) * (if (rising) 1.25f else 0.8f),
                life = 0f,
                maxLife = 90f + Random.nextFloat() * 90f,
                size = 1.2f + Random.nextFloat() * 2.4f
            )
        }

        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life += 1f
            if (p.life >= p.maxLife || p.y < -6f) {
                it.remove()
                continue
            }
            p.x += p.vx + sin((p.life + p.size * 20f) * 0.05f) * 0.12f
            p.y += p.vy
            val fade = 1f - p.life / p.maxLife
            drawCircle(
                color = KriyaColors.GoldStart.copy(alpha = 0.65f * fade),
                radius = p.size * (0.6f + 0.4f * fade),
                center = Offset(p.x, p.y)
            )
        }
        // Reference frame so Compose redraws every animation frame.
        @Suppress("UNUSED_EXPRESSION") frame
    }
}
