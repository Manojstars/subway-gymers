package com.kriyabreathing.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Kriya Talk (v0.6.0 shelf; v0.7.0 dual voice): the first three
 * talks are the free shelf, both voice renders carry nine measured
 * caption lines with identical text, a mid-talk language switch
 * lands on the same line index, and ≥90% listened counts as heard.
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
    fun `talk one is Yaad with two nine-line voice renders`() {
        val yaad = KriyaTalks.todaysTalk()
        assertEquals("yaad-remembrance", yaad.id)
        assertEquals(62, yaad.seconds)          // Hindi (Cautious Harbor)
        assertEquals(70, yaad.secondsEnglish)   // English (Solemn Pillar)
        assertEquals(9, yaad.captionsHindi.size)
        assertEquals(9, yaad.captionsEnglish.size)
        assertEquals("hong_sau", yaad.practiseTechniqueId)
    }

    @Test
    fun `both renders are ordered, gapless after the title, and inside their audio`() {
        val yaad = KriyaTalks.todaysTalk()
        listOf(
            yaad.captionsHindi to yaad.seconds,
            yaad.captionsEnglish to yaad.secondsEnglish
        ).forEach { (caps, seconds) ->
            assertTrue(caps.first().startSec >= 2f)
            caps.forEach { line ->
                assertTrue(line.endSec > line.startSec)
                assertTrue(line.english.isNotBlank())
                assertTrue(line.hindi.isNotBlank())
            }
            for (i in 0 until caps.size - 1) {
                assertEquals(caps[i].endSec, caps[i + 1].startSec, 0.001f)
            }
            assertTrue(caps.last().endSec <= seconds.toFloat())
        }
    }

    @Test
    fun `caption text is identical across languages, timings differ`() {
        val yaad = KriyaTalks.todaysTalk()
        yaad.captionsHindi.zip(yaad.captionsEnglish).forEach { (hi, en) ->
            assertEquals(hi.english, en.english)
            assertEquals(hi.hindi, en.hindi)
        }
        // The blessing line starts at different times per render.
        assertEquals(35.18f, yaad.captionsHindi[5].startSec, 0.001f)
        assertEquals(38.13f, yaad.captionsEnglish[5].startSec, 0.001f)
    }

    @Test
    fun `caption lookup follows each voice`() {
        val yaad = KriyaTalks.todaysTalk()
        assertNull(KriyaTalks.captionAt(yaad.captionsHindi, 1f))
        assertEquals(0, KriyaTalks.captionIndexAt(yaad.captionsHindi, 4f))
        assertEquals(5, KriyaTalks.captionIndexAt(yaad.captionsHindi, 36f))
        assertEquals(5, KriyaTalks.captionIndexAt(yaad.captionsEnglish, 40f))
        assertEquals(8, KriyaTalks.captionIndexAt(yaad.captionsEnglish, 65f))
        assertNull(KriyaTalks.captionAt(yaad.captionsEnglish, 69.5f))
    }

    @Test
    fun `mid-talk language switch lands on the same line index`() {
        val yaad = KriyaTalks.todaysTalk()
        // Hindi line 6 (index 5) at 36s → English line 6 starts 38.13.
        assertEquals(
            38.13f,
            KriyaTalks.switchTargetSec(yaad.captionsHindi, yaad.captionsEnglish, 36f),
            0.001f
        )
        // English line 3 (index 2) at 15s → Hindi line 3 starts 12.69.
        assertEquals(
            12.69f,
            KriyaTalks.switchTargetSec(yaad.captionsEnglish, yaad.captionsHindi, 15f),
            0.001f
        )
        // Title card: position is kept.
        assertEquals(
            1.2f,
            KriyaTalks.switchTargetSec(yaad.captionsHindi, yaad.captionsEnglish, 1.2f),
            0.001f
        )
        // End card: lands at the last line's start.
        assertEquals(
            64.07f,
            KriyaTalks.switchTargetSec(yaad.captionsHindi, yaad.captionsEnglish, 61f),
            0.001f
        )
    }

    @Test
    fun `off keeps the last voice and hindi is the default voice`() {
        val yaad = KriyaTalks.todaysTalk()
        assertEquals(
            yaad.audioResEnglish,
            yaad.audioResFor(TalkLanguage.OFF, TalkLanguage.ENGLISH)
        )
        assertEquals(
            yaad.audioResHindi,
            yaad.audioResFor(TalkLanguage.OFF, TalkLanguage.HINDI)
        )
        assertEquals(yaad.captionsHindi, yaad.captionsFor(TalkLanguage.OFF))
    }

    @Test
    fun `ninety percent listened counts as heard`() {
        assertFalse(KriyaTalks.isHeardAt(55f, 62f))   // 88.7%
        assertTrue(KriyaTalks.isHeardAt(56f, 62f))    // 90.3%
        assertTrue(KriyaTalks.isHeardAt(62f, 62f))
        assertFalse(KriyaTalks.isHeardAt(10f, 0f))
    }

    @Test
    fun `blessing line is the sadhana line in both renders`() {
        val yaad = KriyaTalks.todaysTalk()
        assertTrue(
            yaad.captionsHindi[yaad.blessingLineIndex].english
                .startsWith("Sadhana is not a burden")
        )
        assertTrue(
            yaad.captionsEnglish[yaad.blessingLineIndex].english
                .startsWith("Sadhana is not a burden")
        )
    }

    @Test
    fun `framing line is the agreed honesty line`() {
        assertTrue(KriyaTalks.FRAMING_LINE.contains("inspired by the teachings of Mahavatar Babaji"))
        assertTrue(KriyabaConfig.HONESTY_LINE.contains("not the words of Babaji himself"))
    }
}
