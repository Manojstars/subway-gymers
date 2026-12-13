package com.kriyabreathing.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.data.Anchors
import com.kriyabreathing.app.session.SessionState
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private fun goldBrush() = Brush.verticalGradient(
    listOf(KriyaColors.GoldStart, KriyaColors.GoldEnd)
)

/** Dark Temple recolouring (v0.2.0): instruments read on near-black too. */
private fun trackColor(onDark: Boolean) = if (onDark) DarkTemple.Outline else KriyaColors.Taupe
private fun inkColor(onDark: Boolean) = if (onDark) DarkTemple.Text else KriyaColors.HeadingBrown
private fun bodyColor(onDark: Boolean) = if (onDark) DarkTemple.Muted else KriyaColors.BodyBrown
private fun accentColor(onDark: Boolean) = if (onDark) DarkTemple.Gold else KriyaColors.Ochre
private fun mutedColor(onDark: Boolean) = if (onDark) DarkTemple.Muted else KriyaColors.SecondaryBrown
private fun chipColor(onDark: Boolean) = if (onDark) DarkTemple.BgCard else KriyaColors.GoldTint


// ------------------------------------------------------------- 8 Stroke bars
/**
 * The staircase from the reel: 8 ascending bars, a glowing orb playhead on
 * the current bar and a hairline from the orb toward the crown. On the
 * exhale all bars drain together.
 */
@Composable
fun Staircase(state: SessionState, modifier: Modifier = Modifier, onDark: Boolean = false) {
    Canvas(modifier.fillMaxWidth().height(120.dp)) {
        val n = 8
        val gap = 10f
        val barW = (size.width - gap * (n - 1)) / n
        val maxH = size.height * 0.62f
        val minH = size.height * 0.16f
        val baseY = size.height * 0.86f

        val filledLevels = FloatArray(n)
        if (state.segmentInhale) {
            for (i in 0 until n) {
                filledLevels[i] = when {
                    i < state.segmentIndex -> 1f
                    i == state.segmentIndex -> state.phaseProgress
                    else -> 0f
                }
            }
        } else {
            val remaining = (1f - state.phaseProgress) * n
            for (i in 0 until n) {
                filledLevels[i] = (remaining - i).coerceIn(0f, 1f)
            }
        }

        var orbX = 0f
        var orbY = 0f
        for (i in 0 until n) {
            val h = minH + (maxH - minH) * (i + 1) / n
            val x = i * (barW + gap)
            // taupe bar
            drawRoundRect(
                color = trackColor(onDark), topLeft = Offset(x, baseY - h),
                size = Size(barW, h), cornerRadius = CornerRadius(barW / 2, barW / 2)
            )
            // gold fill
            val fh = h * filledLevels[i]
            if (fh > 1f) {
                drawRoundRect(
                    brush = goldBrush(), topLeft = Offset(x, baseY - fh),
                    size = Size(barW, fh), cornerRadius = CornerRadius(barW / 2, barW / 2)
                )
            }
            // numeral
            if (i == state.segmentIndex && state.segmentInhale) {
                orbX = x + barW / 2
                orbY = baseY - h - 16f
            }
        }
        if (state.segmentInhale && state.segmentIndex >= 0) {
            // hairline from the orb upward, toward the crown
            drawLine(
                color = accentColor(onDark).copy(alpha = 0.5f),
                start = Offset(orbX, orbY - 8f), end = Offset(orbX, 0f), strokeWidth = 1.2f
            )
            drawCircle(color = KriyaColors.GoldStart, radius = 9f, center = Offset(orbX, orbY))
            drawCircle(color = Color(0xFFFFF6D8), radius = 4.5f, center = Offset(orbX, orbY))
        }
    }
}

// ---------------------------------------------------------- Segmented tracks
@Composable
fun SegmentTracks(state: SessionState, modifier: Modifier = Modifier, onDark: Boolean = false) {
    Canvas(modifier.fillMaxWidth().height(96.dp)) {
        val rows = listOf(true, false)   // IN row, OUT row
        val rowH = 26f
        val gapY = size.height * 0.52f
        for ((rowIdx, isIn) in rows.withIndex()) {
            val y = if (rowIdx == 0) size.height * 0.12f else gapY
            val n = state.segmentCount.coerceAtLeast(1)
            val segGap = 8f
            val segW = (size.width - segGap * (n - 1)) / n
            val active = state.segmentInhale == isIn
            for (i in 0 until n) {
                val x = i * (segW + segGap)
                drawRoundRect(
                    color = trackColor(onDark), topLeft = Offset(x, y),
                    size = Size(segW, rowH), cornerRadius = CornerRadius(rowH / 2, rowH / 2)
                )
                if (active) {
                    val frac = when {
                        i < state.segmentIndex -> 1f
                        i == state.segmentIndex -> state.phaseProgress
                        else -> 0f
                    }
                    if (frac > 0f) {
                        drawRoundRect(
                            brush = goldBrush(), topLeft = Offset(x, y),
                            size = Size(segW * frac, rowH),
                            cornerRadius = CornerRadius(rowH / 2, rowH / 2)
                        )
                    }
                    // suspension dot between segments
                    if (i == state.segmentIndex && i < n - 1) {
                        drawCircle(
                            color = accentColor(onDark), radius = 3.5f,
                            center = Offset(x + segW + segGap / 2, y + rowH / 2)
                        )
                    }
                }
            }
        }
    }
}

// --------------------------------------------------------------- Count ring
@Composable
fun CountRing(state: SessionState, modifier: Modifier = Modifier, onDark: Boolean = false) {
    val total = state.cycleLabel.substringAfter("/ ").toIntOrNull() ?: 26
    val done = (state.cycleCount - 1).coerceAtLeast(0)
    val frac = ((done + if (state.inhalePhase) state.phaseProgress else 1f) / total)
        .coerceIn(0f, 1f)
    Box(modifier.size(132.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 9f
            val inset = stroke / 2 + 2f
            drawArc(
                color = trackColor(onDark), startAngle = -90f, sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                style = Stroke(width = stroke)
            )
            drawArc(
                brush = goldBrush(), startAngle = -90f, sweepAngle = 360f * frac,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                style = Stroke(width = stroke)
            )
        }
        Text(
            text = "${state.cycleCount} / $total",
            fontSize = 24.sp, fontWeight = FontWeight.SemiBold,
            color = inkColor(onDark)
        )
    }
}

// -------------------------------------------------------------- Triple arc
@Composable
fun TripleArc(state: SessionState, modifier: Modifier = Modifier, onDark: Boolean = false) {
    Box(modifier.size(210.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 10f
            val inset = stroke + 8f
            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            // (start, sweep) per phase: inhale over the top, hold right, exhale bottom
            val arcs = listOf(-160f to 120f, -30f to 120f, 100f to 120f)
            val colors = listOf(KriyaColors.GoldEnd, accentColor(onDark), KriyaColors.GoldStart)
            arcs.forEachIndexed { i, (start, sweep) ->
                drawArc(
                    color = trackColor(onDark).copy(alpha = 0.55f),
                    startAngle = start, sweepAngle = sweep, useCenter = false,
                    topLeft = topLeft, size = arcSize, style = Stroke(width = stroke)
                )
                val portion = when {
                    state.ombPhase < 0 -> 0f
                    i < state.ombPhase -> 1f
                    i == state.ombPhase -> state.phaseProgress
                    else -> 0f
                }
                if (portion > 0f) {
                    drawArc(
                        color = colors[i], startAngle = start,
                        sweepAngle = sweep * portion, useCenter = false,
                        topLeft = topLeft, size = arcSize, style = Stroke(width = stroke)
                    )
                }
            }
            if (state.ombPhase >= 0) {
                val (start, sweep) = arcs[state.ombPhase]
                val ang = Math.toRadians((start + sweep * state.phaseProgress).toDouble())
                val cx = size.width / 2
                val cy = size.height / 2
                val r = arcSize.width / 2
                val dot = Offset(
                    cx + (r * cos(ang)).toFloat(),
                    cy + (r * sin(ang)).toFloat()
                )
                drawCircle(color = KriyaColors.GoldStart, radius = 10f, center = dot)
                drawCircle(color = Color(0xFFFFF6D8), radius = 5f, center = dot)
            }
        }
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = state.phaseElapsedSec.toInt().toString(),
                fontSize = 38.sp, fontWeight = FontWeight.SemiBold,
                color = inkColor(onDark)
            )
            Text(
                text = when (state.ombPhase) {
                    0 -> "INHALE"; 1 -> "HOLD"; 2 -> "EXHALE"; else -> ""
                },
                fontSize = 12.sp, fontWeight = FontWeight.Medium,
                color = accentColor(onDark)
            )
        }
    }
}

// ------------------------------------------------------- Breath of Fire set
/** Concentric ripples radiating from the navel with every cycle. */
@Composable
fun NavelRipples(anchors: Anchors, pulse: Float, modifier: Modifier = Modifier, onDark: Boolean = false) {
    Canvas(modifier.fillMaxSize()) {
        val cx = size.width * anchors.navel.first
        val cy = size.height * anchors.navel.second
        val maxR = size.width * 0.30f
        for (i in 0..2) {
            val f = (pulse + i / 3f) % 1f
            drawCircle(
                color = KriyaColors.GoldEnd.copy(alpha = 0.45f * (1f - f)),
                radius = 8f + f * maxR, center = Offset(cx, cy),
                style = Stroke(width = 2f)
            )
        }
    }
}

@Composable
fun PulseCounter(state: SessionState, pace: Float, modifier: Modifier = Modifier, onDark: Boolean = false) {
    androidx.compose.foundation.layout.Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = state.cycleCount.toString(),
            fontSize = 44.sp, fontWeight = FontWeight.SemiBold,
            color = inkColor(onDark)
        )
        Text(
            text = "breath cycles", fontSize = 12.sp, color = mutedColor(onDark)
        )
        Row(
            Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(1f, 2f, 3f).forEach { p ->
                val active = pace == p
                Box(
                    Modifier
                        .size(10.dp)
                        .background(
                            if (active) accentColor(onDark) else trackColor(onDark),
                            RoundedCornerShape(50)
                        )
                )
            }
            Text(
                text = "${pace.toInt()} per sec", fontSize = 12.sp,
                color = mutedColor(onDark)
            )
        }
    }
}

// ------------------------------------------------------------- Sat Kriya set
@Composable
fun SatChips(state: SessionState, modifier: Modifier = Modifier, onDark: Boolean = false) {
    val satActive = state.breathPulse < 0.48f
    androidx.compose.foundation.layout.Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            listOf("SAT" to satActive, "NAAM" to !satActive).forEach { (word, active) ->
                Box(
                    Modifier
                        .size(width = 96.dp, height = 46.dp)
                        .background(
                            if (active) goldBrush() else Brush.linearGradient(
                                listOf(trackColor(onDark), trackColor(onDark))
                            ),
                            RoundedCornerShape(23.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = word, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                        color = if (active) KriyaColors.OnGold else bodyColor(onDark)
                    )
                }
            }
        }
        // Pendulum — one full swing per Sat-Naam cycle.
        Canvas(Modifier.fillMaxWidth().height(44.dp)) {
            val cx = size.width / 2
            val topY = 2f
            val len = size.height * 0.78f
            val ang = sin(state.breathPulse * Math.PI * 2).toFloat() * 0.42f
            val end = Offset(cx + len * sin(ang), topY + len * cos(ang))
            drawLine(
                color = accentColor(onDark).copy(alpha = 0.6f),
                start = Offset(cx, topY), end = end, strokeWidth = 1.6f
            )
            drawCircle(color = KriyaColors.GoldIcon, radius = 6f, center = end)
        }
    }
}

// --------------------------------------------------------------- Hong-Sau
@Composable
fun TideLine(state: SessionState, modifier: Modifier = Modifier, onDark: Boolean = false) {
    Box(modifier.fillMaxWidth().height(96.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val midY = size.height * (0.62f - state.breathFullness * 0.28f)
            val amp = size.height * (0.10f + 0.16f * state.breathFullness)
            val t = state.elapsedSeconds + state.phaseProgress
            val path = androidx.compose.ui.graphics.Path()
            val steps = 60
            for (i in 0..steps) {
                val x = size.width * i / steps
                val y = midY + sin(i * 0.32f - t * 1.4f) * amp *
                    sin(Math.PI * i / steps).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(
                path = path, brush = goldBrush(),
                style = Stroke(width = 3f)
            )
        }
        Text(
            text = "Hong",
            fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
            color = accentColor(onDark).copy(alpha = if (state.inhalePhase) 1f else 0.35f),
            modifier = Modifier.align(Alignment.TopStart).padding(start = 10.dp)
        )
        Text(
            text = "Sau",
            fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
            color = accentColor(onDark).copy(alpha = if (state.inhalePhase) 0.35f else 1f),
            modifier = Modifier.align(Alignment.TopEnd).padding(end = 10.dp)
        )
    }
}

// ------------------------------------------------------------ Antar Naad
/**
 * The hand-journey overlay: two glowing hands travel from the navel to the
 * brow as the mantra rises; at SA RANG they open into a lotus bloom.
 */
@Composable
fun MantraHands(state: SessionState, anchors: Anchors, modifier: Modifier = Modifier, onDark: Boolean = false) {
    Canvas(modifier.fillMaxSize()) {
        val j = state.handJourney
        val navelY = size.height * anchors.navel.second
        val browY = size.height * anchors.crown.second
        val y = navelY + (browY - navelY) * j
        val cx = size.width * 0.5f
        val atLotus = state.phaseLabel == "Sa Rang"
        val spread = if (atLotus) size.width * 0.105f else size.width * (0.030f + 0.02f * j)
        val handR = size.width * 0.036f

        // guide trail
        drawLine(
            color = KriyaColors.GoldEnd.copy(alpha = 0.25f),
            start = Offset(cx, navelY), end = Offset(cx, y), strokeWidth = 2f
        )
        // glow disc between the palms
        val glowR = if (atLotus) size.width * 0.085f else size.width * 0.05f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    KriyaColors.GoldStart.copy(alpha = 0.8f), Color.Transparent
                ),
                center = Offset(cx, y), radius = glowR * 1.8f
            ),
            radius = glowR * 1.8f, center = Offset(cx, y)
        )
        // lotus petals at SA RANG
        if (atLotus) {
            for (k in 0..7) {
                rotate(degrees = k * 45f, pivot = Offset(cx, y)) {
                    drawOval(
                        color = chipColor(onDark).copy(alpha = 0.85f),
                        topLeft = Offset(cx - 6f, y - glowR * 1.5f),
                        size = Size(12f, glowR * 0.9f)
                    )
                }
            }
        }
        // the two hands
        listOf(cx - spread, cx + spread).forEach { hx ->
            drawCircle(color = KriyaColors.GoldIcon, radius = handR, center = Offset(hx, y))
            drawCircle(color = Color(0xFFFFF6D8), radius = handR * 0.45f, center = Offset(hx, y))
        }
    }
}

/** Helper so the staircase knows the drain count during exhale. */
fun staircaseFilled(state: SessionState): Int = if (state.segmentInhale) {
    (state.segmentIndex + 1).coerceIn(0, 8)
} else {
    floor((1f - state.phaseProgress) * 8).toInt().coerceIn(0, 8)
}
