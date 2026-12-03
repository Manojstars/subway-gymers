package com.kriyabreathing.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

/** Cream & Gold — the shared design system from the Kriya research (§3). */
object KriyaColors {
    val Cream = Color(0xFFF5ECDD)        // primary background
    val PaleCream = Color(0xFFFAF7EF)    // quiet screens: Hong-Sau, info, rest
    val Vignette = Color(0xFFEFE0C6)
    val GoldStart = Color(0xFFE6B439)
    val GoldEnd = Color(0xFFDEAD2D)
    val GoldTint = Color(0xFFF7E6C8)
    val Ochre = Color(0xFF977D28)
    val Taupe = Color(0xFFD8CBBB)
    val HeadingBrown = Color(0xFF3E382E)
    val BodyBrown = Color(0xFF4A4234)
    val SecondaryBrown = Color(0xFF8A7D68)
    val Aqua = Color(0xFFA8CFC2)         // Sitali only — the one cool exception
    val AquaPale = Color(0xFFDDEEE7)
    val MoonPale = Color(0xFFF3E3BC)
    val White = Color(0xFFFFFDF8)
}

private val KriyaScheme = lightColorScheme(
    primary = KriyaColors.GoldEnd,
    onPrimary = KriyaColors.White,
    secondary = KriyaColors.Ochre,
    background = KriyaColors.Cream,
    onBackground = KriyaColors.HeadingBrown,
    surface = KriyaColors.PaleCream,
    onSurface = KriyaColors.BodyBrown,
    surfaceVariant = KriyaColors.GoldTint,
    onSurfaceVariant = KriyaColors.BodyBrown,
    outline = KriyaColors.Taupe
)

private val KriyaTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp, color = KriyaColors.HeadingBrown
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp, color = KriyaColors.HeadingBrown
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp, color = KriyaColors.HeadingBrown
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 16.sp, color = KriyaColors.BodyBrown
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 14.sp, color = KriyaColors.BodyBrown
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium,
        fontSize = 12.sp, color = KriyaColors.SecondaryBrown
    )
)

@Composable
fun KriyaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KriyaScheme,
        typography = KriyaTypography,
        content = content
    )
}
