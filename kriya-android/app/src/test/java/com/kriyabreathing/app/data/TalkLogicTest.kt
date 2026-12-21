package com.kriyabreathing.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v0.8.1 Talk upgrade logic: greeting, chips, language, honest copy. */
class TalkLogicTest {

    // ---------------------------------------------------------- greeting

    @Test
    fun greetingUsesProfileFirstName() {
        val g = TalkLogic.greeting("Manu Ramamurthy", hindi = false, hour = 8)
        assertTrue(g.contains("Manu"))
        assertFalse(g.contains("Ramamurthy"))
        assertTrue(g.contains("?")) // one gentle question
    }

    @Test
    fun greetingWithoutNameStaysWarm() {
        val g = TalkLogic.greeting("", hindi = false, hour = 8)
        assertTrue(g.contains("dear one"))
        assertTrue(g.contains("?"))
        assertEquals(g, TalkLogic.greeting(null, hindi = false, hour = 8))
    }

    @Test
    fun greetingHindiNameAware() {
        val g = TalkLogic.greeting("Manu", hindi = true, hour = 8)
        assertTrue(g.contains("Manu"))
        assertTrue(g.any { it in '\u0900'..'\u097F' })
        assertTrue(g.contains("?"))
    }

    @Test
    fun greetingTimeOfDay() {
        assertTrue(TalkLogic.greeting("A", false, 7).startsWith("Good morning"))
        assertTrue(TalkLogic.greeting("A", false, 19).startsWith("Good evening"))
        assertTrue(TalkLogic.greeting("A", false, 13).startsWith("Namaste"))
    }

    @Test
    fun spokenNameSanitizes() {
        assertEquals("Manu", TalkLogic.spokenName("  Manu!!! Ramamurthy "))
        assertEquals("", TalkLogic.spokenName("12345"))
        assertTrue(TalkLogic.spokenName("A".repeat(40)).length <= 24)
    }

    // -------------------------------------------------------------- chips

    @Test
    fun chipsGroundedInTodayAndLearnStage() {
        val chips = TalkLogic.suggestionChips(
            todayTechniqueName = "Hong-Sau",
            learnStageTitle = "Foundations",
            learnLessonTitle = "What Kriya Is",
            hindi = false
        )
        assertEquals(3, chips.size)
        assertTrue(chips[0].contains("Hong-Sau"))
        assertTrue(chips[1].contains("Foundations"))
        assertTrue(chips[1].contains("What Kriya Is"))
        assertTrue(chips[2].contains("breath", ignoreCase = true))
    }

    @Test
    fun chipsNeverNameInitiationOnlyMaterial() {
        val chips = TalkLogic.suggestionChips(
            todayTechniqueName = "Kriya Pranayama",
            learnStageTitle = "Foundations",
            learnLessonTitle = "Talabya Kriya — initiation",
            hindi = false
        )
        val joined = chips.joinToString(" ").lowercase()
        assertFalse(joined.contains("kriya pranayama"))
        assertFalse(joined.contains("talabya"))
        assertFalse(joined.contains("initiation"))
        assertEquals(3, chips.size)
    }

    @Test
    fun chipsMakeNoMedicalClaims() {
        val banned = listOf("cure", "heal", "treat", "disease", "blood pressure", "anxiety disorder")
        for (hindi in listOf(false, true)) {
            val chips = TalkLogic.suggestionChips("Sitali", "Foundations", "The Breath", hindi)
            val joined = chips.joinToString(" ").lowercase()
            banned.forEach { assertFalse("chip claims: $it", joined.contains(it)) }
        }
    }

    @Test
    fun chipsHindiAndFallbacks() {
        val chips = TalkLogic.suggestionChips(null, null, null, hindi = true)
        assertEquals(3, chips.size)
        chips.forEach { assertTrue(it.any { c -> c in '\u0900'..'\u097F' }) }
    }

    // ----------------------------------------------------------- language

    @Test
    fun languageFollowsUser() {
        assertTrue(TalkLogic.detectHindi("मेरी श्वास बेचैन है", currentHindi = false))
        assertFalse(TalkLogic.detectHindi("My breath is restless", currentHindi = true))
        // Hinglish in Latin script: English UI/recognition, backend
        // answers Hinglish in kind.
        assertFalse(TalkLogic.detectHindi("mera mann shant nahi hai", currentHindi = true))
    }

    @Test
    fun languageKeepsCurrentWithoutLetters() {
        assertTrue(TalkLogic.detectHindi("ॐ 🙏", currentHindi = true))
        assertFalse(TalkLogic.detectHindi("ॐ 🙏", currentHindi = false))
        assertTrue(TalkLogic.detectHindi("", currentHindi = true))
    }

    @Test
    fun micHintEveryStateBothLanguages() {
        for (hindi in listOf(false, true)) {
            val hints = listOf(
                TalkLogic.micHint(listening = true, speaking = false, asking = false, hindi),
                TalkLogic.micHint(listening = false, speaking = true, asking = false, hindi),
                TalkLogic.micHint(listening = false, speaking = false, asking = true, hindi),
                TalkLogic.micHint(listening = false, speaking = false, asking = false, hindi)
            )
            assertEquals(4, hints.toSet().size)
            hints.forEach { assertTrue(it.isNotBlank()) }
        }
    }

    // ------------------------------------------------------- honest states

    @Test
    fun offlineLabelSaysNotLiveKriyaba() {
        assertTrue(TalkLogic.offlineExcerptLabel(false).contains("not live Kriyaba"))
        assertTrue(TalkLogic.offlineExcerptLabel(true).any { it in '\u0900'..'\u097F' })
    }

    @Test
    fun capCopyHonestWhilePremiumHidden() {
        for (hindi in listOf(false, true)) {
            val body = TalkLogic.capBody(premiumEnabled = false, freeDailyQuestions = 5, hindi)
            assertFalse(body.contains("Premium"))
            assertTrue(body.contains("5"))
        }
        // When Premium returns, its copy returns with it.
        assertTrue(TalkLogic.capBody(true, 5, false).contains("Premium"))
    }

    @Test
    fun footerNeverCountsDownWhilePremiumHidden() {
        val line = TalkLogic.footerLine(
            premiumEnabled = false, isPremium = false, consent = true,
            libraryMode = false, remaining = 0, freeDailyQuestions = 5, hindi = false
        )
        assertEquals("Unlimited questions", line)
    }

    @Test
    fun footerCountsDownOnlyForFreeWithPremiumEnabled() {
        assertEquals(
            "3 of 5 free questions left today",
            TalkLogic.footerLine(true, false, true, false, 3, 5, false)
        )
        assertNull(TalkLogic.footerLine(true, false, false, false, 3, 5, false))
        assertNull(TalkLogic.footerLine(true, false, true, true, 3, 5, false))
        assertTrue(TalkLogic.footerLine(true, true, true, false, 0, 5, false)!!.contains("unlimited"))
    }

    @Test
    fun partialReplyContinuePrompt() {
        assertTrue(TalkLogic.continuePrompt(false).contains("continue", ignoreCase = true))
        assertTrue(TalkLogic.partialReplyNote(false).isNotBlank())
        assertTrue(TalkLogic.slowReplyNote(false).contains("longer"))
        assertTrue(TalkLogic.slowReplyNote(true).any { it in '\u0900'..'\u097F' })
    }

    // -------------------------------------------------------------- player

    @Test
    fun seekClampsInsideTalk() {
        assertEquals(0f, TalkLogic.clampSeek(5f, -10f, 62f), 0.001f)
        assertEquals(62f, TalkLogic.clampSeek(58f, 10f, 62f), 0.001f)
        assertEquals(25f, TalkLogic.clampSeek(15f, 10f, 62f), 0.001f)
    }

    @Test
    fun speedLabels() {
        assertEquals(listOf("0.75×", "1×", "1.25×", "1.5×"), TalkLogic.SPEEDS.map { TalkLogic.speedLabel(it) })
    }
}
