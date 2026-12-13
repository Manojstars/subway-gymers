package com.kriyabreathing.app.ui

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * WCAG contrast guardrails for the Temple Gold tokens (Master Prompt
 * §2 / store standard F3): body text >= 4.5:1, UI graphics >= 3:1.
 * These tests fail the build if a future palette tweak reintroduces
 * gold-on-cream icon contrast failures.
 */
class ContrastTest {

    private fun luminance(c: Color): Double {
        fun channel(v: Float): Double {
            val x = v.toDouble()
            return if (x <= 0.03928) x / 12.92 else ((x + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    }

    private fun ratio(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
    }

    private fun assertAtLeast(what: String, fg: Color, bg: Color, min: Double) {
        val r = ratio(fg, bg)
        assertTrue("$what contrast $r < $min", r >= min)
    }

    @Test
    fun lightTextPairsPassAA() {
        assertAtLeast("HeadingBrown/Cream", KriyaColors.HeadingBrown, KriyaColors.Cream, 4.5)
        assertAtLeast("BodyBrown/Cream", KriyaColors.BodyBrown, KriyaColors.Cream, 4.5)
        assertAtLeast("SecondaryBrown/Cream", KriyaColors.SecondaryBrown, KriyaColors.Cream, 4.5)
        assertAtLeast("Ochre/Cream", KriyaColors.Ochre, KriyaColors.Cream, 4.5)
        assertAtLeast("Ochre/PaleCream", KriyaColors.Ochre, KriyaColors.PaleCream, 4.5)
        assertAtLeast("Success/Cream", KriyaColors.Success, KriyaColors.Cream, 4.5)
        assertAtLeast("Warning/Cream", KriyaColors.Warning, KriyaColors.Cream, 4.5)
        assertAtLeast("ErrorRed/Cream", KriyaColors.ErrorRed, KriyaColors.Cream, 4.5)
        assertAtLeast("OnGold/GoldEnd", KriyaColors.OnGold, KriyaColors.GoldEnd, 4.5)
        assertAtLeast("GoldTint/HeadingBrown", KriyaColors.GoldTint, KriyaColors.HeadingBrown, 4.5)
    }

    @Test
    fun lightGraphicsPassThreeToOne() {
        assertAtLeast("GoldIcon/Cream", KriyaColors.GoldIcon, KriyaColors.Cream, 3.0)
        assertAtLeast("GoldIcon/PaleCream", KriyaColors.GoldIcon, KriyaColors.PaleCream, 3.0)
        assertAtLeast("GoldIcon/GoldTint", KriyaColors.GoldIcon, KriyaColors.GoldTint, 3.0)
        assertAtLeast("FocusRing/Cream", KriyaColors.FocusRing, KriyaColors.Cream, 3.0)
        assertAtLeast("OutlineStrong/Cream", KriyaColors.OutlineStrong, KriyaColors.Cream, 3.0)
        assertAtLeast("White/GoldIcon", KriyaColors.White, KriyaColors.GoldIcon, 3.0)
    }

    @Test
    fun darkTemplePairsPass() {
        assertAtLeast("Text/Bg", DarkTemple.Text, DarkTemple.Bg, 4.5)
        assertAtLeast("Muted/Bg", DarkTemple.Muted, DarkTemple.Bg, 4.5)
        assertAtLeast("Muted/BgCard", DarkTemple.Muted, DarkTemple.BgCard, 4.5)
        assertAtLeast("Gold/Bg", DarkTemple.Gold, DarkTemple.Bg, 3.0)
        assertAtLeast("OnGold/Gold", DarkTemple.OnGold, DarkTemple.Gold, 4.5)
        assertAtLeast("Faint/Bg", DarkTemple.Faint, DarkTemple.Bg, 3.0)
    }
}
