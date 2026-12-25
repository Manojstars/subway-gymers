package com.kriyabreathing.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.R

/** The medallion presented as a medallion (J1 kill-list fix): circular,
 *  ring intact, radial gold bloom behind — never a cropped banner.
 *  v0.3.0: with [breathing], Babaji breathes very subtly at idle
 *  (6 s in, 6 s out) so he feels alive on arrival; reduced-motion
 *  keeps him still. */
@Composable
fun Medallion(
    sizeDp: Int = 190,
    bloomAlpha: Float = 0.35f,
    onDark: Boolean = false,
    breathing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    var frameMs by remember { mutableStateOf(0L) }
    LaunchedEffect(breathing, reducedMotion) {
        if (breathing && !reducedMotion) {
            while (true) withFrameMillis { frameMs = it }
        }
    }
    val idle = if (breathing && !reducedMotion) {
        com.kriyabreathing.app.session.BreathMotion.idle(frameMs)
    } else null
    val curve = idle?.let { ((it.fullness - 0.22f) / 0.26f).coerceIn(0f, 1f) } ?: 0f
    val imgScale = 1f + 0.010f * curve
    val bloom = bloomAlpha * (0.8f + 0.45f * curve)

    Box(modifier.size(sizeDp.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size((sizeDp * 1.55f).dp)) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        KriyaColors.GoldStart.copy(alpha = bloom),
                        KriyaColors.GoldStart.copy(alpha = bloom * 0.35f),
                        Color.Transparent
                    ),
                    center = center, radius = size.minDimension / 2f
                ),
                radius = size.minDimension / 2f, center = center
            )
        }
        Image(
            painter = painterResource(R.drawable.art_front),
            contentDescription = "Kriyaba, the golden teacher",
            modifier = Modifier
                .size(sizeDp.dp)
                .graphicsLayer {
                    scaleX = imgScale; scaleY = imgScale
                    transformOrigin = TransformOrigin(0.5f, 0.8f)
                }
                .clip(CircleShape)
                .border(2.dp, if (onDark) DarkTemple.Gold else KriyaColors.GoldIcon, CircleShape),
            contentScale = ContentScale.Crop,
            // Square medallion in a square circle: exact fit, face
            // focal in the upper third (bias is a no-op at 1:1 and
            // keeps the framing if the box ever changes shape).
            alignment = androidx.compose.ui.BiasAlignment(0f, -0.35f)
        )
    }
}

/**
 * v0.8.0 scene header: a wide crop of a scene render (cave, learn,
 * sit-together, diary) as a rounded banner. Decorative by default
 * ([contentDescription] null) — the screen title carries meaning.
 */
@Composable
fun SceneHeaderImage(
    artRes: Int,
    contentDescription: String? = null,
    heightDp: Int = 150,
    modifier: Modifier = Modifier,
    // v0.8.2: face focal point of the (square) render. The wide
    // banner crops vertically; biasing the crop to the focal
    // point keeps Babaji's face in frame instead of centre-
    // cropping through his chest and cutting the head off.
    focalX: Float = 0.5f,
    focalY: Float = 0.30f
) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(RoundedCornerShape(Tokens.RadiusCard))
            .border(1.dp, KriyaColors.GoldIcon.copy(alpha = 0.55f), RoundedCornerShape(Tokens.RadiusCard))
    ) {
        val containerAspect = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 1f
        val (visibleW, visibleH) =
            com.kriyabreathing.app.data.ImageFit.visibleFraction(containerAspect)
        Image(
            painter = painterResource(artRes),
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alignment = androidx.compose.ui.BiasAlignment(
                com.kriyabreathing.app.data.ImageFit.bias(focalX, visibleW),
                com.kriyabreathing.app.data.ImageFit.bias(focalY, visibleH)
            )
        )
    }
}

/**
 * v0.8.2 pose fit: where the pose itself matters (detail,
 * caution, info emblem, paywall shelf) the full square render
 * is shown contain-fit — never cropped, never stretched — over
 * a dimmed cover-crop of itself, so the card grid stays filled
 * edge to edge and the whole figure (raised arms, crossed legs)
 * is always visible.
 */
@Composable
fun PoseFitImage(
    artRes: Int,
    contentDescription: String?,
    heightDp: Int,
    modifier: Modifier = Modifier,
    focalX: Float = 0.5f,
    focalY: Float = 0.30f
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(RoundedCornerShape(Tokens.RadiusCard))
            .background(DarkTemple.Bg)
            .border(1.dp, KriyaColors.GoldIcon.copy(alpha = 0.55f), RoundedCornerShape(Tokens.RadiusCard)),
        contentAlignment = Alignment.Center
    ) {
        // Backdrop: same art, cover-cropped to the focal point,
        // dimmed so the fitted pose reads as the subject.
        Image(
            painter = painterResource(artRes),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alignment = androidx.compose.ui.BiasAlignment(
                com.kriyabreathing.app.data.ImageFit.bias(focalX, 0.6f),
                com.kriyabreathing.app.data.ImageFit.bias(focalY, 0.6f)
            ),
            alpha = 0.45f
        )
        Image(
            painter = painterResource(artRes),
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
            alignment = Alignment.Center
        )
    }
}

@Composable
fun ScreenTopBar(title: String, onBack: () -> Unit, onDark: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                KriyaIcons.Back, contentDescription = "Back",
                tint = if (onDark) DarkTemple.Text else KriyaColors.BodyBrown
            )
        }
        Text(
            title, fontFamily = KriyaFonts.Display, fontSize = 21.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (onDark) DarkTemple.Text else KriyaColors.HeadingBrown
        )
    }
}

@Composable
fun GoldPrimaryButton(text: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    // v0.9.1: press scale 0.97 (spring) on the primary action.
    val pressSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Button(
        onClick = onClick, enabled = enabled, interactionSource = pressSource,
        colors = ButtonDefaults.buttonColors(
            containerColor = KriyaColors.GoldEnd,
            contentColor = KriyaColors.OnGold,
            disabledContainerColor = KriyaColors.Taupe,
            disabledContentColor = KriyaColors.BodyBrown
        ),
        modifier = modifier.fillMaxWidth().height(54.dp).kriyaPressScale(pressSource),
        shape = RoundedCornerShape(Tokens.RadiusPill)
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text, fontFamily = KriyaFonts.Display, fontSize = 20.sp,
        fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
        modifier = modifier.padding(top = 24.dp, bottom = 4.dp)
    )
}

/** Designed empty state (Master Prompt §3): message + one next step. */
@Composable
fun EmptyState(title: String, body: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(KriyaIcons.Lotus, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(34.dp))
        Text(
            title, fontFamily = KriyaFonts.Display, fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 12.dp)
        )
        Text(
            body, fontSize = 14.sp, color = KriyaColors.BodyBrown,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp)
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(14.dp))
            GoldPrimaryButton(actionLabel, Modifier.fillMaxWidth(0.8f), onClick = onAction)
        }
    }
}

@Composable
fun LoadingState(label: String = "Preparing your sitting…") {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(color = KriyaColors.GoldIcon)
        Text(label, fontSize = 14.sp, color = KriyaColors.BodyBrown, modifier = Modifier.padding(top = 12.dp))
        // v0.9.1: shimmer skeleton — loading states only.
        Spacer(Modifier.height(16.dp))
        ShimmerBar(width = 220.dp)
        Spacer(Modifier.height(8.dp))
        ShimmerBar(width = 160.dp)
    }
}

/** Designed error state: what happened + what to do next. */
@Composable
fun ErrorState(title: String, body: String, retryLabel: String = "Try again", onRetry: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(KriyaIcons.Question, contentDescription = null, tint = KriyaColors.ErrorRed, modifier = Modifier.size(32.dp))
        Text(
            title, fontFamily = KriyaFonts.Display, fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold, color = KriyaColors.HeadingBrown,
            textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp)
        )
        Text(body, fontSize = 14.sp, color = KriyaColors.BodyBrown, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
        if (onRetry != null) {
            TextButton(onClick = onRetry, modifier = Modifier.padding(top = 8.dp)) {
                Text(retryLabel, color = KriyaColors.Ochre, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun PremiumBadge(onDark: Boolean = false) {
    // v0.7.1: no Premium badges anywhere while Premium is hidden.
    if (!com.kriyabreathing.app.data.PremiumConfig.ENABLED) return
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (onDark) DarkTemple.BgCard else KriyaColors.GoldTint)
            .padding(horizontal = 9.dp, vertical = 4.dp)
            .semantics { contentDescription = "Premium" },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(KriyaIcons.Lock, contentDescription = null, tint = KriyaColors.Ochre, modifier = Modifier.size(13.dp))
        Text(" Premium", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = KriyaColors.Ochre)
    }
}

// ------------------------------------------------- flow-safe filter chips
/**
 * v0.6.1 (Manu's phone test): chips in a plain Row get squeezed to
 * near-zero width when the row overflows, wrapping their label one
 * letter per line ("Routines" rendered as a vertical column).
 * [KriyaChipFlow] is the only sanctioned chip container: a FlowRow
 * measures every chip at its intrinsic width and flows overflow to
 * the next line, so chips can never squeeze — at any width or font
 * scale. [KriyaFilterChip] locks the label to a single line and a
 * consistent minimum height.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KriyaChipFlow(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) { content() }
}

@Composable
fun KriyaFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    colors: androidx.compose.material3.SelectableChipColors = FilterChipDefaults.filterChipColors(),
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    // v0.9.1: selection animates — gold ring fades/grows in and
    // the chip settles at 1.03 while selected; press scale 0.97.
    // Border/scale are draw-only: chip size and flow never move.
    val reducedMotion = rememberReducedMotion()
    val ringColor by androidx.compose.animation.animateColorAsState(
        targetValue = if (selected) KriyaColors.GoldIcon else Color.Transparent,
        animationSpec = if (reducedMotion) androidx.compose.animation.core.snap()
            else androidx.compose.animation.core.tween(KriyaMotion.MicroMs, easing = KriyaMotion.Standard),
        label = "chipRing"
    )
    val selectScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (selected && !reducedMotion) 1.03f else 1f,
        animationSpec = if (reducedMotion) androidx.compose.animation.core.snap()
            else KriyaMotion.indicatorSpring(),
        label = "chipSelectScale"
    )
    val pressSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        interactionSource = pressSource,
        // Single-line, no soft wrap: the label can never break into
        // per-letter columns, and every chip keeps the same height.
        label = { Text(label, maxLines = 1, softWrap = false) },
        colors = colors,
        modifier = modifier.heightIn(min = 48.dp)
            .graphicsLayer { scaleX = selectScale; scaleY = selectScale }
            .kriyaPressScale(pressSource)
            .border(1.5.dp, ringColor, RoundedCornerShape(8.dp))
    )
}

// ------------------------------------------------- technique artwork v2
/**
 * v0.6.1: every library/home card used to show the identical
 * medallion. v0.8.0: each technique shows its own pose/hero render
 * (TechniqueVisuals), plus a per-technique accent ring and a small
 * badge glyph drawn from the technique's breath instrument.
 */
/**
 * v0.8.0: cards show the technique's own picture from the
 * [com.kriyabreathing.app.data.TechniqueVisuals] map — its pose
 * render, or the Babaji hero for crossfade techniques.
 */
fun techniqueArtRes(t: com.kriyabreathing.app.data.Technique): Int =
    com.kriyabreathing.app.data.TechniqueVisuals.forTechnique(t).artwork.artRes

/** Crop bias so tall pose artwork keeps the head inside the circle. */
fun techniqueArtAlignment(t: com.kriyabreathing.app.data.Technique): Alignment {
    // Circular thumbs are square-on-square (exact fit, full pose
    // visible); the bias records the measured face focal point so
    // any future non-square thumb crops toward the face.
    val art = com.kriyabreathing.app.data.TechniqueVisuals.forTechnique(t).artwork
    return androidx.compose.ui.BiasAlignment(
        com.kriyabreathing.app.data.ImageFit.bias(art.focalX, 0.8f),
        com.kriyabreathing.app.data.ImageFit.bias(art.focalY, 0.8f)
    )
}

/** Accent per technique — deterministic from the id, all ≥3:1 as graphics on PaleCream. */
fun techniqueAccent(t: com.kriyabreathing.app.data.Technique): Color {
    val palette = listOf(
        Color(0xFF96690B), // gold
        Color(0xFF3E7C6B), // deep teal
        Color(0xFFA63A2E), // terracotta
        Color(0xFF3F6B34), // leaf
        Color(0xFF44548C), // indigo
        Color(0xFF7C4A6E)  // plum
    )
    // Seed mixes id + instrument so no two techniques share the full
    // (art, accent, glyph) treatment — guarded by LibraryCardLogicTest.
    return palette[((t.id.hashCode() + t.instrument.ordinal * 7 +
        com.kriyabreathing.app.data.TechniqueVisuals.forTechnique(t).artwork.ordinal * 13)
        and Int.MAX_VALUE) % palette.size]
}

/** "Segmented Breath 4:4" -> ("Segmented Breath", "4:4") so the ratio
 *  renders as a pill instead of orphaning on a second title line. */
fun splitTitleRatio(title: String): Pair<String, String?> {
    val m = Regex("""\s+(\d+(?:[:\-]\d+)+)$""").find(title) ?: return title to null
    return title.removeRange(m.range).trim() to m.groupValues[1]
}

@Composable
fun InstrumentGlyph(instrument: com.kriyabreathing.app.data.Instrument, color: Color, modifier: Modifier = Modifier) {
    if (instrument == com.kriyabreathing.app.data.Instrument.MANTRA_HANDS) {
        Text("ॐ", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = color, modifier = modifier)
        return
    }
    Canvas(modifier.size(16.dp)) {
        val w = size.width; val h = size.height
        val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
        when (instrument) {
            com.kriyabreathing.app.data.Instrument.COUNT_RING -> {
                val r = w * 0.34f
                for (i in 0 until 8) {
                    val a = (i / 8f) * 2f * Math.PI.toFloat()
                    drawCircle(color, w * 0.07f, Offset(w / 2 + r * kotlin.math.cos(a), h / 2 + r * kotlin.math.sin(a)))
                }
            }
            com.kriyabreathing.app.data.Instrument.STAIRCASE -> {
                val p = Path().apply {
                    moveTo(w * 0.08f, h * 0.85f)
                    lineTo(w * 0.36f, h * 0.85f); lineTo(w * 0.36f, h * 0.58f)
                    lineTo(w * 0.64f, h * 0.58f); lineTo(w * 0.64f, h * 0.32f)
                    lineTo(w * 0.92f, h * 0.32f)
                }
                drawPath(p, color, style = stroke)
            }
            com.kriyabreathing.app.data.Instrument.TRACKS -> {
                drawLine(color, Offset(w * 0.08f, h * 0.38f), Offset(w * 0.92f, h * 0.38f), stroke.width, StrokeCap.Round)
                drawLine(color, Offset(w * 0.08f, h * 0.66f), Offset(w * 0.92f, h * 0.66f), stroke.width, StrokeCap.Round)
                drawCircle(color, w * 0.09f, Offset(w * 0.5f, h * 0.38f))
            }
            com.kriyabreathing.app.data.Instrument.TRIPLE_ARC -> {
                for (i in 0 until 3) {
                    val inset = w * (0.10f + i * 0.16f)
                    drawArc(color, startAngle = 200f, sweepAngle = 140f, useCenter = false,
                        topLeft = Offset(inset, inset), size = Size(w - 2 * inset, h - 2 * inset), style = stroke)
                }
            }
            com.kriyabreathing.app.data.Instrument.PULSE_COUNTER -> {
                val p = Path().apply {
                    moveTo(w * 0.05f, h * 0.55f)
                    lineTo(w * 0.32f, h * 0.55f); lineTo(w * 0.45f, h * 0.22f)
                    lineTo(w * 0.58f, h * 0.82f); lineTo(w * 0.68f, h * 0.55f)
                    lineTo(w * 0.95f, h * 0.55f)
                }
                drawPath(p, color, style = stroke)
            }
            com.kriyabreathing.app.data.Instrument.SAT_CHIPS -> {
                for (i in 0 until 3) {
                    drawRoundRect(color,
                        topLeft = Offset(w * (0.08f + i * 0.32f), h * 0.38f),
                        size = Size(w * 0.24f, h * 0.26f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.06f))
                }
            }
            com.kriyabreathing.app.data.Instrument.TIDE -> {
                val p = Path().apply {
                    moveTo(w * 0.05f, h * 0.5f)
                    cubicTo(w * 0.3f, h * 0.15f, w * 0.45f, h * 0.85f, w * 0.65f, h * 0.5f)
                    cubicTo(w * 0.8f, h * 0.25f, w * 0.9f, h * 0.4f, w * 0.96f, h * 0.5f)
                }
                drawPath(p, color, style = stroke)
            }
            else -> { // NONE: still point
                drawCircle(color, w * 0.30f, center, style = stroke)
                drawCircle(color, w * 0.08f, center)
            }
        }
    }
}

/** Circular technique artwork with accent ring + instrument badge. */
@Composable
fun TechniqueArtwork(
    technique: com.kriyabreathing.app.data.Technique,
    sizeDp: Int = 72,
    modifier: Modifier = Modifier
) {
    val accent = techniqueAccent(technique)
    Box(modifier.size(sizeDp.dp)) {
        Image(
            painter = painterResource(techniqueArtRes(technique)),
            contentDescription = technique.name,
            modifier = Modifier.fillMaxSize().clip(CircleShape).border(2.dp, accent, CircleShape),
            contentScale = ContentScale.Crop,
            alignment = techniqueArtAlignment(technique)
        )
        Box(
            Modifier.align(Alignment.BottomEnd).size(28.dp).clip(CircleShape)
                .background(KriyaColors.PaleCream).border(1.5.dp, accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            InstrumentGlyph(technique.instrument, accent)
        }
    }
}

/** Small pill for a breath ratio ("4:4") shown beside the duration. */
@Composable
fun RatioPill(ratio: String, accent: Color) {
    Text(
        ratio, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = accent,
        maxLines = 1, softWrap = false,
        modifier = Modifier.clip(RoundedCornerShape(8.dp))
            .background(KriyaColors.GoldTint)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}
