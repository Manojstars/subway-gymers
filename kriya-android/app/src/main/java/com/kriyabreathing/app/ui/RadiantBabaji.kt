package com.kriyabreathing.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kriyabreathing.app.R
import com.kriyabreathing.app.data.Artwork
import com.kriyabreathing.app.session.BreathMotion
import com.kriyabreathing.app.session.BreathMotionState
import com.kriyabreathing.app.session.RadianceLogic
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private class RadianceMote(
    var angle: Float, var radius: Float, var speed: Float,
    var life: Float, var maxLife: Float, var size: Float
)

/**
 * The golden Babaji with radiance emanating outward (v0.7.1,
 * Manu 2026-12-16: "add radiance emanating outside Babaji" +
 * "make it super graphic").
 *
 * Artwork: Manu's golden Babaji (1080×1350, bundled full
 * resolution as art_kriyaba_golden — the same asset the Talk
 * with Kriyaba stage uses), circle-cropped head-safe with the
 * blessing hand visible. The figure is never painted over
 * (Hong-Sau panel lesson): all radiance — halo, rays, heart
 * gather, motes — lives around him and flows beyond the
 * medallion edge with the breath ([RadianceLogic]).
 *
 * Reduced motion: one calm static radiance, no particle motion.
 */
@Composable
fun RadiantBabajiFigure(
    breath: BreathMotionState,
    running: Boolean,
    modifier: Modifier = Modifier,
    onDark: Boolean = true
) {
    val reducedMotion = rememberReducedMotion()
    val params = RadianceLogic.params(breath, running, reducedMotion)

    var frameMs by remember { mutableStateOf(0L) }
    LaunchedEffect(reducedMotion, running) {
        if (!reducedMotion && running) {
            while (true) withFrameMillis { frameMs = it }
        }
    }
    val tSec = frameMs / 1000f
    val rayRotation = if (reducedMotion || !running) 0f else (tSec * 1f) % 360f

    val motes = remember { mutableListOf<RadianceMote>() }
    var lastMs by remember { mutableStateOf(0L) }
    var spawnAcc by remember { mutableStateOf(0f) }

    val goldCore = if (onDark) Color(0xFFFFF3C4) else Color(0xFFF7D774)
    val goldRay = if (onDark) DarkTemple.Gold else Color(0xFFD9A441)
    val themeGain = if (onDark) 1f else 0.72f

    Box(
        modifier
            .aspectRatio(1f)
            .semantics {
                contentDescription = "Babaji in meditation, golden light radiating outward"
            },
        contentAlignment = Alignment.Center
    ) {
        // Radiance field: halo, rays and motes around the figure.
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w * 0.5f, h * 0.5f)
            val medallionR = w * 0.38f
            // Figure inset is 0.76 of the box, centred: hero nose
            // y=0.17 → 0.12+0.76*0.17≈0.25; heart y=0.37 → ≈0.40
            // (v0.8.2 re-measured; was 0.34/0.55, below the face).
            val head = Offset(w * 0.5f, h * 0.25f)
            val heart = Offset(w * 0.5f, h * 0.40f)

            // Halo behind the head.
            val haloR = w * (0.40f + 0.10f * params.haloAlpha)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        goldCore.copy(alpha = 0.55f * params.haloAlpha * themeGain),
                        goldRay.copy(alpha = 0.22f * params.haloAlpha * themeGain),
                        Color.Transparent
                    ),
                    center = head, radius = haloR
                ),
                radius = haloR, center = head
            )

            // Heart gather: light resting at the heart, seen around
            // the silhouette — never an opaque fill over the body.
            val heartR = w * (0.30f + 0.08f * params.heartAlpha)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        goldCore.copy(alpha = 0.30f * params.heartAlpha * themeGain),
                        Color.Transparent
                    ),
                    center = heart, radius = heartR
                ),
                radius = heartR, center = heart
            )

            // Rays emanating outward beyond the medallion edge.
            val rayCount = 12
            for (i in 0 until rayCount) {
                val baseAngle = (i * (360f / rayCount) + rayRotation) * (PI.toFloat() / 180f)
                val long = i % 2 == 0
                val reach = medallionR * params.rayReach * if (long) 1f else 0.78f
                val r0 = medallionR * 0.82f
                val halfWidth = 0.055f // radians
                val a1 = baseAngle - halfWidth
                val a2 = baseAngle + halfWidth
                val tip = Offset(center.x + reach * cos(baseAngle), center.y + reach * sin(baseAngle))
                val path = Path().apply {
                    moveTo(center.x + r0 * cos(a1), center.y + r0 * sin(a1))
                    lineTo(tip.x, tip.y)
                    lineTo(center.x + r0 * cos(a2), center.y + r0 * sin(a2))
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            goldRay.copy(alpha = 0.34f * params.rayAlpha * themeGain),
                            goldRay.copy(alpha = 0.10f * params.rayAlpha * themeGain),
                            Color.Transparent
                        ),
                        center = center, radius = reach
                    )
                )
            }

            // Motes drifting with the breath (out on exhale, in on inhale).
            if (!reducedMotion && running && params.moteDrift != 0f) {
                val dt = if (lastMs == 0L) 0.016f else ((frameMs - lastMs) / 1000f).coerceIn(0f, 0.05f)
                lastMs = frameMs
                spawnAcc += dt * 7f
                while (spawnAcc >= 1f) {
                    spawnAcc -= 1f
                    val outward = params.moteDrift > 0f
                    motes += RadianceMote(
                        angle = Random.nextFloat() * 2f * PI.toFloat(),
                        radius = if (outward) medallionR * 0.95f else medallionR * 1.45f,
                        speed = (0.05f + Random.nextFloat() * 0.05f) * w,
                        life = 0f,
                        maxLife = 1.6f + Random.nextFloat() * 1.2f,
                        size = 1.6f + Random.nextFloat() * 2.2f
                    )
                }
                val iter = motes.iterator()
                while (iter.hasNext()) {
                    val m = iter.next()
                    m.life += dt
                    m.radius += params.moteDrift * m.speed * dt
                    if (m.life >= m.maxLife || m.radius < medallionR * 0.6f || m.radius > w * 0.52f) {
                        iter.remove()
                        continue
                    }
                    val fade = (1f - m.life / m.maxLife).coerceIn(0f, 1f)
                    drawCircle(
                        color = goldCore.copy(alpha = 0.55f * fade * themeGain),
                        radius = m.size,
                        center = Offset(
                            center.x + m.radius * cos(m.angle),
                            center.y + m.radius * sin(m.angle)
                        )
                    )
                }
            }
        }

        // The figure: v0.8.0 inhale/exhale pair crossfading with
        // fullness inside the radiance, circle-cropped. Reduced
        // motion rests on the hero still.
        Box(
            Modifier
                .fillMaxSize(0.76f)
                .graphicsLayer {
                    scaleX = params.figureScale
                    scaleY = params.figureScale
                    transformOrigin = TransformOrigin(0.5f, 0.85f)
                }
                .clip(CircleShape)
                .border(
                    width = 1.5.dp,
                    color = goldRay.copy(alpha = 0.35f + 0.35f * params.haloAlpha),
                    shape = CircleShape
                )
        ) {
            if (reducedMotion) {
                Image(
                    painter = painterResource(Artwork.BABAJI_HERO.artRes),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alignment = BiasAlignment(0f, -0.55f)
                )
            } else {
                Image(
                    painter = painterResource(Artwork.BABAJI_EXHALE.artRes),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alignment = BiasAlignment(0f, -0.55f)
                )
                Image(
                    painter = painterResource(Artwork.BABAJI_INHALE.artRes),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        alpha = BreathMotion.crossfadeAlpha(breath.fullness)
                    },
                    contentScale = ContentScale.Crop,
                    alignment = BiasAlignment(0f, -0.55f)
                )
            }
        }
    }
}
