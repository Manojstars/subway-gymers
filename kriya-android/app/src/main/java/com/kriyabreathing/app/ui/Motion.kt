package com.kriyabreathing.app.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * v0.9.1 motion system (Master Prompt §4): one token family for
 * every UI transition. Durations stay inside 150–300 ms; reduced
 * motion collapses everything to a single 120 ms fade (or no
 * movement at all for press/stagger/parallax). Breath tempos,
 * world-chanting sync and initiation-only stillness are NOT
 * governed here and must never be retimed from these tokens.
 *
 * The chooser ([KriyaMotion.plan]) is pure logic over tab index /
 * navigation depth so it is unit-tested without Compose; the
 * Compose builders below only translate a plan into specs.
 * All movement is graphicsLayer/alpha — never layout.
 */
object KriyaMotion {
    const val MicroMs = 150
    const val StandardMs = 220
    const val CeremonyMs = 300
    /** Reduced-motion fade: short, movement-free. */
    const val ReducedMs = 120
    /** Ambient current-node pulse (not a UI transition). */
    const val PulseMs = 1200

    const val PressScale = 0.97f
    const val EnterScale = 0.96f
    const val ExitScale = 0.98f

    const val StaggerStepMs = 24
    const val StaggerMaxItems = 8

    // Cubic-bezier control points (Material emphasized family,
    // softened for the temple tone). Endpoints are exact 0/1.
    val Emphasized: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val Decelerate: Easing = CubicBezierEasing(0f, 0f, 0f, 1f)
    val Standard: Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val Accelerate: Easing = CubicBezierEasing(0.3f, 0f, 1f, 1f)

    fun <T> pressSpring(): SpringSpec<T> =
        spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
    fun <T> indicatorSpring(): SpringSpec<T> =
        spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
    fun <T> nodeSpring(): SpringSpec<T> =
        spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow)

    enum class Kind { TAB, PUSH, POP, CEREMONY, FADE, REDUCED }

    /**
     * @param direction +1 = moving forward/rightward, -1 = back,
     * 0 = no horizontal travel.
     * @param slideFraction horizontal travel as a fraction of width.
     */
    data class Plan(
        val kind: Kind,
        val durationMs: Int,
        val direction: Int,
        val slideFraction: Float,
        val enterScale: Float,
        val fadeThrough: Boolean
    )

    /**
     * Choose a transition from navigation facts only.
     * [fromTab]/[toTab] are bottom-nav indices or null off-tab;
     * [fromDepth]/[toDepth] are stack depths (tab = 0).
     * [ceremony] marks session/completion entry.
     */
    fun plan(
        fromTab: Int?,
        toTab: Int?,
        fromDepth: Int,
        toDepth: Int,
        ceremony: Boolean = false,
        reducedMotion: Boolean = false
    ): Plan {
        if (reducedMotion) {
            return Plan(Kind.REDUCED, ReducedMs, 0, 0f, 1f, fadeThrough = false)
        }
        if (ceremony) {
            return Plan(Kind.CEREMONY, CeremonyMs, 0, 0f, EnterScale, fadeThrough = true)
        }
        if (fromTab != null && toTab != null && fromTab != toTab) {
            val dir = if (toTab > fromTab) 1 else -1
            return Plan(Kind.TAB, StandardMs, dir, 1f / 12f, 1f, fadeThrough = true)
        }
        if (toDepth > fromDepth) {
            return Plan(Kind.PUSH, StandardMs, 1, 1f / 6f, EnterScale, fadeThrough = false)
        }
        if (toDepth < fromDepth) {
            return Plan(Kind.POP, StandardMs, -1, 1f / 6f, EnterScale, fadeThrough = false)
        }
        if (fromTab != null && toTab != null) {
            // Same tab re-selected / first composition: gentle fade.
            return Plan(Kind.FADE, MicroMs, 0, 0f, 1f, fadeThrough = true)
        }
        // Same-depth swap between detail screens (lesson → detail):
        // shared-axis forward, so the relationship still reads.
        return Plan(Kind.PUSH, StandardMs, 1, 1f / 6f, EnterScale, fadeThrough = false)
    }

    /** Stagger delay for list item [index]; capped, none if reduced. */
    fun staggerDelayMs(index: Int, reducedMotion: Boolean = false): Int {
        if (reducedMotion || index < 0 || index >= StaggerMaxItems) return 0
        return index * StaggerStepMs
    }

    fun staggerApplies(index: Int, reducedMotion: Boolean = false): Boolean =
        !reducedMotion && index in 0 until StaggerMaxItems

    /**
     * Split streamed reply text into sentence chunks for the
     * per-sentence reveal. Keeps terminal punctuation (incl.
     * Devanagari danda) attached; never drops or reorders text:
     * chunks joined with single spaces equal the trimmed input
     * with whitespace runs collapsed.
     */
    fun sentenceChunks(text: String): List<String> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()
        val chunks = mutableListOf<String>()
        val current = StringBuilder()
        var i = 0
        while (i < trimmed.length) {
            val c = trimmed[i]
            current.append(c)
            if (c in ".!?।…") {
                // Absorb closing quotes/brackets after punctuation.
                var j = i + 1
                while (j < trimmed.length && trimmed[j] in "\"'”’)") {
                    current.append(trimmed[j]); j++
                }
                val next = trimmed.getOrNull(j)
                if (next == null || next.isWhitespace()) {
                    chunks += current.toString().trim()
                    current.clear()
                    i = j
                    while (i < trimmed.length && trimmed[i].isWhitespace()) i++
                    continue
                }
            }
            i++
        }
        val rest = current.toString().trim()
        if (rest.isNotEmpty()) chunks += rest
        return chunks.filter { it.isNotEmpty() }
    }
}

/** Translate a [KriyaMotion.Plan] into an AnimatedContent spec. */
fun KriyaMotion.Plan.toContentTransform(): ContentTransform {
    val enter: EnterTransition
    val exit: ExitTransition
    when (kind) {
        KriyaMotion.Kind.REDUCED -> {
            enter = fadeIn(tween(durationMs, easing = KriyaMotion.Standard))
            exit = fadeOut(tween(durationMs, easing = KriyaMotion.Standard))
        }
        KriyaMotion.Kind.FADE -> {
            enter = fadeIn(tween(durationMs, easing = KriyaMotion.Decelerate))
            exit = fadeOut(tween(durationMs, easing = KriyaMotion.Accelerate))
        }
        KriyaMotion.Kind.CEREMONY -> {
            enter = fadeIn(tween(durationMs, easing = KriyaMotion.Emphasized)) +
                scaleIn(tween(durationMs, easing = KriyaMotion.Emphasized), initialScale = enterScale)
            exit = fadeOut(tween(KriyaMotion.StandardMs, easing = KriyaMotion.Accelerate))
        }
        KriyaMotion.Kind.TAB -> {
            // Fade-through: exit settles first, enter fades in over
            // it with a slight travel in the tab direction.
            enter = fadeIn(
                tween(durationMs, delayMillis = durationMs / 3, easing = KriyaMotion.Decelerate)
            ) + slideInHorizontally(
                tween(durationMs, easing = KriyaMotion.Emphasized)
            ) { (it * slideFraction * direction).toInt() }
            exit = fadeOut(
                tween(durationMs * 2 / 3, easing = KriyaMotion.Accelerate)
            ) + slideOutHorizontally(
                tween(durationMs, easing = KriyaMotion.Emphasized)
            ) { (-it * slideFraction * direction).toInt() }
        }
        KriyaMotion.Kind.PUSH, KriyaMotion.Kind.POP -> {
            enter = fadeIn(tween(durationMs, easing = KriyaMotion.Decelerate)) +
                slideInHorizontally(
                    tween(durationMs, easing = KriyaMotion.Emphasized)
                ) { (it * slideFraction * direction).toInt() } +
                scaleIn(tween(durationMs, easing = KriyaMotion.Emphasized), initialScale = enterScale)
            exit = fadeOut(tween(durationMs, easing = KriyaMotion.Accelerate)) +
                slideOutHorizontally(
                    tween(durationMs, easing = KriyaMotion.Emphasized)
                ) { (-it * slideFraction / 2 * direction).toInt() } +
                scaleOut(tween(durationMs, easing = KriyaMotion.Emphasized), targetScale = KriyaMotion.ExitScale)
        }
    }
    return ContentTransform(enter, exit, 0f, SizeTransform(clip = false))
}

/** Convenience for AnimatedContent transitionSpec lambdas. */
fun AnimatedContentTransitionScope<*>.kriyaTransition(plan: KriyaMotion.Plan): ContentTransform =
    plan.toContentTransform()

// ---------------------------------------------------------- press feel

/**
 * Press scale (0.97, spring back) driven by [source]. Reduced
 * motion: no scale — the ripple alone confirms the tap.
 * Graphics-layer only; semantics and target size unchanged.
 */
@Composable
fun Modifier.kriyaPressScale(source: MutableInteractionSource): Modifier {
    val reducedMotion = rememberReducedMotion()
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) KriyaMotion.PressScale else 1f,
        animationSpec = if (reducedMotion) snap() else KriyaMotion.pressSpring(),
        label = "pressScale"
    )
    return this.graphicsLayer { scaleX = scale; scaleY = scale }
}

/**
 * Drop-in replacement for `Modifier.clickable { }` on cards/rows:
 * same semantics and ripple, plus the press scale. Apply after
 * size/padding modifiers exactly where clickable sat.
 */
@Composable
fun Modifier.kriyaClickable(
    enabled: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit
): Modifier {
    val source = remember { MutableInteractionSource() }
    return this
        .kriyaPressScale(source)
        .clickable(
            interactionSource = source,
            indication = ripple(),
            enabled = enabled,
            role = role,
            onClick = onClick
        )
}

// ---------------------------------------------------------- list stagger

/**
 * Subtle first-appearance rise for list item [index]: fade +
 * 10dp lift, 24 ms apart, first [KriyaMotion.StaggerMaxItems]
 * items only. Later items and reduced motion appear at once.
 * Alpha/translation only — TalkBack order and layout unchanged.
 */
@Composable
fun Modifier.staggeredAppear(index: Int): Modifier {
    val reducedMotion = rememberReducedMotion()
    if (!KriyaMotion.staggerApplies(index, reducedMotion)) return this
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(KriyaMotion.staggerDelayMs(index).toLong())
        shown = true
    }
    val progress by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(KriyaMotion.StandardMs, easing = KriyaMotion.Decelerate),
        label = "staggerAppear"
    )
    return this.graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * 10.dp.toPx()
    }
}

// ---------------------------------------------------------- temple glow

/**
 * Static gradient-mesh depth: two soft radial gold glows (temple
 * lamplight) drawn behind content. No animation, no blur pass —
 * one drawBehind with radial brushes, safe on low-end GPUs.
 * Apply after the screen background so it sits above the ground
 * and below every child. Text contrast is unaffected: glows are
 * ≤14% gold over cream / ≤18% over dark temple.
 */
fun Modifier.templeGlow(dark: Boolean = false): Modifier = this.drawBehind {
    val glow = if (dark) DarkTemple.Gold else KriyaColors.GoldStart
    val a1 = if (dark) 0.18f else 0.14f
    val a2 = if (dark) 0.10f else 0.08f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glow.copy(alpha = a1), Color.Transparent),
            center = Offset(size.width * 0.85f, size.height * 0.04f),
            radius = size.width * 0.75f
        ),
        radius = size.width * 0.75f,
        center = Offset(size.width * 0.85f, size.height * 0.04f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glow.copy(alpha = a2), Color.Transparent),
            center = Offset(size.width * 0.05f, size.height * 0.42f),
            radius = size.width * 0.65f
        ),
        radius = size.width * 0.65f,
        center = Offset(size.width * 0.05f, size.height * 0.42f)
    )
}

/**
 * Glass panel surface: translucent temple surface + hairline gold
 * border. Translucency is over the cream/glow ground only, so
 * body-text contrast stays at the PaleCream/GoldTint level.
 */
fun Modifier.glassPanel(dark: Boolean = false, radius: Dp = Tokens.RadiusCard): Modifier {
    val fill = if (dark) DarkTemple.BgRaised.copy(alpha = 0.82f)
        else KriyaColors.PaleCream.copy(alpha = 0.82f)
    val edge = if (dark) DarkTemple.Gold.copy(alpha = 0.35f)
        else KriyaColors.GoldIcon.copy(alpha = 0.35f)
    return this
        .clip(RoundedCornerShape(radius))
        .background(fill)
        .border(1.dp, edge, RoundedCornerShape(radius))
}

// ---------------------------------------------------------- shimmer

/**
 * Loading-only shimmer bar (profile-loading skeleton, Talk
 * thinking). Infinite sweep exists only while composed; reduced
 * motion renders a still bar. Decorative: no semantics.
 */
@Composable
fun ShimmerBar(width: Dp, height: Dp = 14.dp, dark: Boolean = false, modifier: Modifier = Modifier) {
    val reducedMotion = rememberReducedMotion()
    val base = if (dark) DarkTemple.BgCard else KriyaColors.GoldTint
    val shine = if (dark) DarkTemple.Gold.copy(alpha = 0.35f) else KriyaColors.White.copy(alpha = 0.75f)
    var phase by remember { mutableStateOf(0f) }
    LaunchedEffect(reducedMotion) {
        if (!reducedMotion) {
            val start = withFrameMillisSafe()
            while (true) {
                val now = withFrameMillisSafe()
                phase = ((now - start) % 1400L) / 1400f
            }
        }
    }
    Box(
        modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(base)
            .drawBehind {
                if (!reducedMotion) {
                    val x = (phase * 1.6f - 0.3f) * size.width
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, shine, Color.Transparent),
                            startX = x - size.width * 0.35f,
                            endX = x + size.width * 0.35f
                        )
                    )
                }
            }
    )
}

private suspend fun withFrameMillisSafe(): Long =
    androidx.compose.runtime.withFrameMillis { it }

// ---------------------------------------------------------- streamed text

/**
 * Talk streaming reveal: each new sentence fades in (150 ms)
 * while earlier sentences hold still. Sentence-per-line keeps
 * growth append-only — no reflow jump of text already read.
 * Reduced motion: text appears whole, instantly.
 */
@Composable
fun StreamingText(
    text: String,
    color: Color,
    fontSizeSp: Int = 14,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val chunks = remember(text) { KriyaMotion.sentenceChunks(text) }
    if (reducedMotion || chunks.size <= 1) {
        Text(text, fontSize = fontSizeSp.sp, color = color, modifier = modifier)
        return
    }
    Column(modifier) {
        chunks.forEachIndexed { index, chunk ->
            key(index) {
                var shown by remember { mutableStateOf(index == 0) }
                LaunchedEffect(Unit) { shown = true }
                val alpha by animateFloatAsState(
                    targetValue = if (shown) 1f else 0f,
                    animationSpec = tween(KriyaMotion.MicroMs, easing = KriyaMotion.Decelerate),
                    label = "sentenceReveal"
                )
                Text(
                    chunk,
                    fontSize = fontSizeSp.sp,
                    color = color,
                    modifier = Modifier.graphicsLayer { this.alpha = alpha }
                )
            }
        }
    }
}

/** Animated weight helper for nav labels (crossfade via alpha). */
@Composable
fun Modifier.navSelectScale(selected: Boolean): Modifier {
    val reducedMotion = rememberReducedMotion()
    val scale by animateFloatAsState(
        targetValue = if (selected && !reducedMotion) 1.14f else 1f,
        animationSpec = if (reducedMotion) snap() else KriyaMotion.indicatorSpring(),
        label = "navIconScale"
    )
    return this.graphicsLayer { scaleX = scale; scaleY = scale }
}

@Composable
fun NavLabel(text: String, selected: Boolean, selectedColor: Color, unselectedColor: Color) {
    val reducedMotion = rememberReducedMotion()
    val alpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0.72f,
        animationSpec = if (reducedMotion) snap()
            else tween(KriyaMotion.MicroMs, easing = KriyaMotion.Standard),
        label = "navLabelAlpha"
    )
    Text(
        text,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        color = if (selected) selectedColor else unselectedColor,
        modifier = Modifier.graphicsLayer { this.alpha = alpha }
    )
}
