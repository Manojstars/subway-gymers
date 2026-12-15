package com.kriyabreathing.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Kriya Talk (v0.6.0): the first three talks are the free shelf
 * (matching the Talks gate), caption timings cover the audio
 * without gaps or overlaps, and the blessing line is the
 * sadhana-as-love line the sample blooms on.
 */
class KriyaTalksTest {

    @Test
    fun `first three talks are free, the rest premium`() {
        assertTrue(KriyaTalks.isFree(0))
        assertTrue(KriyaTalks.isFree(1))
        assertTrue(KriyaTalks.isFree(2))
        assertFalse(KriyaTalks.isFree(3))
        assertTrue(KriyaTalks.canPlay(3, isPremium = true))
        assertFalse(KriyaTalks.canPlay(3, isPremium = false))
        assertTrue(KriyaTalks.canPlay(0, isPremium = false))
    }

    @Test
    fun `talk one is Yaad with nine timed captions`() {
        val yaad = KriyaTalks.todaysTalk()
        assertEquals("yaad-remembrance", yaad.id)
        assertEquals(74, yaad.seconds)
        assertEquals(9, yaad.captions.size)
        assertEquals("hong_sau", yaad.practiseTechniqueId)
    }

    @Test
    fun `captions are ordered, gapless after the title, and inside the audio`() {
        val yaad = KriyaTalks.todaysTalk()
        val caps = yaad.captions
        // Title card first: no caption before the voice begins.
        assertTrue(caps.first().startSec >= 3f)
        caps.forEach { line ->
            assertTrue(line.endSec > line.startSec)
            assertTrue(line.english.isNotBlank())
            assertTrue(line.hindi.isNotBlank())
        }
        for (i in 0 until caps.size - 1) {
            assertEquals(caps[i].endSec, caps[i + 1].startSec, 0.001f)
        }
        assertTrue(caps.last().endSec <= yaad.seconds.toFloat())
    }

    @Test
    fun `caption lookup follows the voice`() {
        val yaad = KriyaTalks.todaysTalk()
        assertNull(KriyaTalks.captionAt(yaad, 1f))           // title card
        assertEquals(0, KriyaTalks.captionIndexAt(yaad, 5f)) // "Child…"
        assertEquals(4, KriyaTalks.captionIndexAt(yaad, 36f)) // morning sitting
        assertEquals(8, KriyaTalks.captionIndexAt(yaad, 67f)) // mantra
        assertNull(KriyaTalks.captionAt(yaad, 72f))           // end card
    }

    @Test
    fun `blessing line is the sadhana line`() {
        val yaad = KriyaTalks.todaysTalk()
        val blessing = yaad.captions[yaad.blessingLineIndex]
        assertTrue(blessing.english.startsWith("Sadhana is not a burden"))
    }

    @Test
    fun `framing line is the agreed honesty line`() {
        assertTrue(KriyaTalks.FRAMING_LINE.contains("inspired by the teachings of Mahavatar Babaji"))
        assertTrue(KriyabaConfig.HONESTY_LINE.contains("not the words of Babaji himself"))
    }
}
