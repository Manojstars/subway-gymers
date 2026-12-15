package com.kriyabreathing.app.ui

import com.kriyabreathing.app.data.Techniques
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v0.6.1 library-card fixes: ratio split + distinct artwork treatments. */
class LibraryCardLogicTest {

    @Test
    fun `ratio suffix splits into a pill`() {
        val (title, ratio) = splitTitleRatio("Segmented Breath 4:4")
        assertEquals("Segmented Breath", title)
        assertEquals("4:4", ratio)
    }

    @Test
    fun `dash ratio splits too`() {
        val (title, ratio) = splitTitleRatio("Come Back 5-5-5")
        assertEquals("Come Back", title)
        assertEquals("5-5-5", ratio)
    }

    @Test
    fun `plain titles are untouched`() {
        val (title, ratio) = splitTitleRatio("Sitali Pranayama")
        assertEquals("Sitali Pranayama", title)
        assertNull(ratio)
        // A trailing word with a hyphen is not a ratio.
        val (t2, r2) = splitTitleRatio("One-Minute Breath")
        assertEquals("One-Minute Breath", t2)
        assertNull(r2)
    }

    @Test
    fun `every guided technique has a distinct treatment`() {
        // Treatment = (base art, accent, instrument glyph). No two guided
        // techniques may render identically on a card.
        val treatments = Techniques.guided.map { t ->
            Triple(techniqueArtRes(t), techniqueAccent(t), t.instrument)
        }
        assertEquals(
            "duplicate card treatments: " +
                treatments.groupBy { it }.filterValues { it.size > 1 }.keys,
            treatments.size, treatments.distinct().size
        )
    }

    @Test
    fun `artwork varies beyond a single medallion`() {
        val arts = Techniques.guided.map { techniqueArtRes(it) }.distinct()
        assertTrue("expected several base arts, got ${arts.size}", arts.size >= 4)
        assertNotNull(arts)
    }
}
