package com.kriyabreathing.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriyabreathing.app.R

/**
 * Temple Gold design system v0.2.0 (Master Prompt §2).
 * Colours derived in OKLCH (documented per token), baked to sRGB.
 * One token family, two themes: daylight "study" (cream + gold) and the
 * per-screen "Dark Temple" variant for sitting. Body text ≥ 4.5:1,
 * UI ≥ 3:1 in both themes. On-gold text is dark umber, never white.
 */
object KriyaColors {
    val Cream = Color(0xFFF6EEDD)         // oklch(0.95 0.03 85) background
    val PaleCream = Color(0xFFFBF7EE)     // oklch(0.98 0.015 85) surface
    val Vignette = Color(0xFFEFDFC2)      // oklch(0.91 0.04 82)
    val GoldStart = Color(0xFFE8B93E)     // oklch(0.80 0.14 86)
    val GoldEnd = Color(0xFFD9A62B)       // oklch(0.74 0.13 84) primary
    val GoldTint = Color(0xFFF7E7C3)      // oklch(0.93 0.06 86)
    val Ochre = Color(0xFF7C651F)         // oklch(0.50 0.10 82) gold-as-text ≥4.5:1
    // Deep temple gold for icons, borders, focus rings and small
    // graphics on light surfaces: 4.21:1 on Cream, 4.54:1 on
    // PaleCream, 3.97:1 on GoldTint (WCAG graphics >=3:1). GoldEnd /
    // GoldStart stay for large fills and artwork only, always with
    // OnGold text (6.86:1 / 8.31:1).
    val GoldIcon = Color(0xFF96690B)
    val OutlineStrong = Color(0xFF8F8168) // interactive borders >=3:1 on light
    val Taupe = Color(0xFFD8CBBB)         // decorative outline
    val HeadingBrown = Color(0xFF382F22)  // oklch(0.30 0.02 70) ink
    val BodyBrown = Color(0xFF463C2C)     // oklch(0.36 0.025 70)
    val SecondaryBrown = Color(0xFF6B5D47) // oklch(0.47 0.03 70) darkened from v0.1.0
    val Aqua = Color(0xFFA8CFC2)
    val AquaPale = Color(0xFFDDEEE7)
    val MoonPale = Color(0xFFF3E3BC)
    val White = Color(0xFFFFFDF8)
    val OnGold = Color(0xFF2E2410)        // text on gold — never white
    val Success = Color(0xFF3F6B34)       // 5.41:1 on Cream
    val Warning = Color(0xFF855C0D)       // 5.15:1 on Cream
    val ErrorRed = Color(0xFFA63A2E)
    val FocusRing = Color(0xFF96690B)     // = GoldIcon, graphics >=3:1
}

/** The Dark Temple variant — session & silence scenes (J1#1). */
object DarkTemple {
    val Bg = Color(0xFF17110B)            // oklch(0.16 0.02 60)
    val BgRaised = Color(0xFF241B12)      // oklch(0.22 0.025 60)
    val BgCard = Color(0xFF2C2115)        // oklch(0.26 0.03 62)
    val Text = Color(0xFFF3EAD2)          // oklch(0.93 0.03 85)
    val Muted = Color(0xFFC2B299)         // oklch(0.76 0.03 80) ≥4.5:1 on Bg
    val Faint = Color(0xFF8F8168)         // UI-only ≥3:1
    val Gold = Color(0xFFF0C04A)          // oklch(0.82 0.13 88)
    val GoldDeep = Color(0xFFC99A2E)
    val Outline = Color(0xFF4A3A24)
    val OnGold = Color(0xFF241A08)
}

object NeutralRamp {
    val N50 = Color(0xFFFBF7EE); val N100 = Color(0xFFF6EEDD); val N200 = Color(0xFFEFDFC2)
    val N300 = Color(0xFFD8CBBB); val N400 = Color(0xFFB7A888); val N500 = Color(0xFF8F8168)
    val N600 = Color(0xFF6B5D47); val N700 = Color(0xFF463C2C); val N800 = Color(0xFF382F22)
    val N900 = Color(0xFF241B12)
}

object Tokens {
    val Space4 = 4.dp; val Space8 = 8.dp; val Space12 = 12.dp
    val Space16 = 16.dp; val Space20 = 20.dp; val Space24 = 24.dp; val Space32 = 32.dp
    val RadiusSmall = 10.dp; val RadiusCard = 16.dp; val RadiusLarge = 22.dp; val RadiusPill = 26.dp
    const val MotionMicroMs = 150
    const val MotionStandardMs = 220 // v0.9.1 motion tokens: 150/220/300 (Motion.kt)
    const val MotionCeremonyMs = 300
    const val ChromeFadeDelayMs = 4000L
}

object KriyaFonts {
    val Display = FontFamily(
        Font(R.font.noto_serif_regular, FontWeight.Normal),
        Font(R.font.noto_serif_semibold, FontWeight.SemiBold),
        Font(R.font.noto_serif_semibold, FontWeight.Bold),
        Font(R.font.noto_serif_italic, FontWeight.Normal, FontStyle.Italic)
    )
    val Text = FontFamily(
        Font(R.font.noto_sans_regular, FontWeight.Normal),
        Font(R.font.noto_sans_medium, FontWeight.Medium),
        Font(R.font.noto_sans_semibold, FontWeight.SemiBold),
        Font(R.font.noto_sans_semibold, FontWeight.Bold)
    )
}

private val KriyaLightScheme = lightColorScheme(
    primary = KriyaColors.GoldEnd, onPrimary = KriyaColors.OnGold,
    primaryContainer = KriyaColors.GoldTint, onPrimaryContainer = KriyaColors.HeadingBrown,
    secondary = KriyaColors.Ochre, onSecondary = KriyaColors.White,
    background = KriyaColors.Cream, onBackground = KriyaColors.HeadingBrown,
    surface = KriyaColors.PaleCream, onSurface = KriyaColors.BodyBrown,
    surfaceVariant = KriyaColors.GoldTint, onSurfaceVariant = KriyaColors.BodyBrown,
    outline = KriyaColors.OutlineStrong, outlineVariant = KriyaColors.Taupe,
    error = KriyaColors.ErrorRed, onError = KriyaColors.White
)

private val KriyaDarkScheme = darkColorScheme(
    primary = DarkTemple.Gold, onPrimary = DarkTemple.OnGold,
    primaryContainer = DarkTemple.BgCard, onPrimaryContainer = DarkTemple.Text,
    secondary = DarkTemple.GoldDeep, onSecondary = DarkTemple.OnGold,
    background = DarkTemple.Bg, onBackground = DarkTemple.Text,
    surface = DarkTemple.BgRaised, onSurface = DarkTemple.Text,
    surfaceVariant = DarkTemple.BgCard, onSurfaceVariant = DarkTemple.Muted,
    outline = DarkTemple.Faint, outlineVariant = DarkTemple.Outline,
    error = Color(0xFFE08A7D), onError = DarkTemple.OnGold
)

private fun typography(ink: Color, body: Color, muted: Color) = Typography(
    displayMedium = TextStyle(fontFamily = KriyaFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 40.sp, lineHeight = 48.sp, color = ink),
    headlineMedium = TextStyle(fontFamily = KriyaFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 36.sp, color = ink),
    titleLarge = TextStyle(fontFamily = KriyaFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp, color = ink),
    titleMedium = TextStyle(fontFamily = KriyaFonts.Text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp, color = ink),
    bodyLarge = TextStyle(fontFamily = KriyaFonts.Text, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp, color = body),
    bodyMedium = TextStyle(fontFamily = KriyaFonts.Text, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp, color = body),
    bodySmall = TextStyle(fontFamily = KriyaFonts.Text, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp, color = muted),
    labelMedium = TextStyle(fontFamily = KriyaFonts.Text, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, color = muted)
)

private val KriyaTypography = typography(KriyaColors.HeadingBrown, KriyaColors.BodyBrown, KriyaColors.SecondaryBrown)
private val KriyaDarkTypography = typography(DarkTemple.Text, DarkTemple.Text, DarkTemple.Muted)

/**
 * v0.9.1: light/dark crossfade — key scheme surfaces and the
 * typography ink animate together (220 ms) so text never sits
 * unreadable on a half-swapped ground. Reduced motion: instant.
 * Content is composed once (no Crossfade duplication, so session
 * side effects can never double-fire on a theme change).
 */
@Composable
fun KriyaTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    val reducedMotion = rememberReducedMotion()
    val spec = if (reducedMotion) snap<Color>()
        else tween<Color>(KriyaMotion.StandardMs, easing = KriyaMotion.Standard)
    val target = if (darkTheme) KriyaDarkScheme else KriyaLightScheme
    val background by animateColorAsState(target.background, spec, label = "themeBg")
    val surface by animateColorAsState(target.surface, spec, label = "themeSurface")
    val surfaceVariant by animateColorAsState(target.surfaceVariant, spec, label = "themeSurfaceVariant")
    val primary by animateColorAsState(target.primary, spec, label = "themePrimary")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "themePrimaryContainer")
    val onBackground by animateColorAsState(target.onBackground, spec, label = "themeOnBg")
    val onSurface by animateColorAsState(target.onSurface, spec, label = "themeOnSurface")
    val ink by animateColorAsState(
        if (darkTheme) DarkTemple.Text else KriyaColors.HeadingBrown, spec, label = "themeInk"
    )
    val body by animateColorAsState(
        if (darkTheme) DarkTemple.Text else KriyaColors.BodyBrown, spec, label = "themeBody"
    )
    val muted by animateColorAsState(
        if (darkTheme) DarkTemple.Muted else KriyaColors.SecondaryBrown, spec, label = "themeMuted"
    )
    MaterialTheme(
        colorScheme = target.copy(
            background = background, surface = surface,
            surfaceVariant = surfaceVariant, primary = primary,
            primaryContainer = primaryContainer,
            onBackground = onBackground, onSurface = onSurface
        ),
        typography = typography(ink, body, muted),
        content = content
    )
}
