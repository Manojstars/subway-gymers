package com.kriyabreathing.app.data

import com.kriyabreathing.app.session.SessionPanelLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v0.7.4 friction fixes (FEATURE-USABILITY-REPORT-2026-12-20):
 * Hindi lesson Listen + daily quote wiring (real defects — the
 * Hindi scripts/translations existed but never surfaced), the
 * "Breathe first" deferred profile, age-skip semantics, the
 * de-duplicated Sit-now row, and session-chrome auto-hide rules.
 */
class FrictionFixesTest {

    // ------------------------------------------ Hindi lesson Listen
    @Test
    fun everyLessonHasAHindiListenScript() {
        val lessons = LearnContent.stages.flatMap { it.lessons }
        assertEquals(28, lessons.size)
        lessons.forEach { lesson ->
            assertTrue(
                "lesson ${lesson.id} must carry a Hindi listen script",
                lesson.listenTextHi.isNotBlank()
            )
        }
    }

    @Test
    fun hindiListenSpeaksTheHindiScriptNotTheEnglishRead() {
        LearnContent.stages.flatMap { it.lessons }.forEach { lesson ->
            assertEquals(lesson.listenTextHi, lesson.listenFor(ContentLanguage.HI))
            assertNotEquals(lesson.read, lesson.listenFor(ContentLanguage.HI))
        }
    }

    @Test
    fun englishListenSpeaksTheEnglishScript() {
        LearnContent.stages.flatMap { it.lessons }.forEach { lesson ->
            val expected = lesson.listenText.ifBlank { lesson.read }
            assertEquals(expected, lesson.listenFor(ContentLanguage.EN))
        }
    }

    @Test
    fun listenFallsBackWhenHindiScriptMissing() {
        val lesson = Lesson(
            id = "x", title = "X", minutes = 1, read = "read text",
            practiseTechniqueId = null, practiseNote = "", reflectPrompt = "",
            listenText = "english script", listenTextHi = ""
        )
        assertEquals("english script", lesson.listenFor(ContentLanguage.HI))
        assertEquals("english script", lesson.listenFor(ContentLanguage.EN))
    }

    // ------------------------------------------ Hindi daily quote
    @Test
    fun everyQuoteHasAHindiTranslation() {
        assertEquals(40, Quotes.bank.size)
        Quotes.bank.forEach { quote ->
            assertTrue(quote.textHi.isNotBlank())
            assertEquals(quote.textHi, quote.textFor(ContentLanguage.HI))
            assertEquals(quote.text, quote.textFor(ContentLanguage.EN))
        }
    }

    @Test
    fun todaysQuoteFollowsTheChosenLanguage() {
        assertEquals(
            Quotes.forToday().textHi,
            Quotes.forToday(ContentLanguage.HI)
        )
        assertEquals(
            Quotes.forToday().text,
            Quotes.forToday(ContentLanguage.EN)
        )
    }

    @Test
    fun contentLanguageFromCode() {
        assertEquals(ContentLanguage.HI, ContentLanguage.fromCode("hi"))
        assertEquals(ContentLanguage.EN, ContentLanguage.fromCode("en"))
        assertEquals(ContentLanguage.EN, ContentLanguage.fromCode(null))
        assertEquals(ContentLanguage.EN, ContentLanguage.fromCode("fr"))
    }

    // ------------------------------------------ Breathe first / deferred
    @Test
    fun deferredProfileSkipsWelcomeWithoutNagging() {
        val deferred = ProfileLogic.deferredProfile(googleSub = null, nowMillis = 7L)
        assertTrue(deferred.profileDeferred)
        assertFalse(deferred.welcomeComplete)
        assertEquals("", deferred.preferredName)
        assertEquals(AgeBand.UNSPECIFIED, deferred.ageBand)
        assertEquals(
            WelcomeDecision.SKIP,
            ProfileLogic.welcomeDecision(
                deferred, legacyOnboardingComplete = false, totalSessions = 0
            )
        )
    }

    @Test
    fun deferredProfileCodecRoundTrips() {
        val deferred = ProfileLogic.deferredProfile(googleSub = "sub-1", nowMillis = 9L)
        assertEquals(deferred, ProfileCodec.decode(ProfileCodec.encode(deferred)))
        // Pre-v0.7.4 payloads (no profileDeferred key) decode as not deferred.
        val legacy = ProfileCodec.decode(
            """{"name":"Asha","ageBand":"25_34","welcomeComplete":true}"""
        )
        assertFalse(legacy!!.profileDeferred)
        assertEquals(
            WelcomeDecision.SKIP,
            ProfileLogic.welcomeDecision(legacy, false, 0)
        )
    }

    @Test
    fun completingProfileClearsDeferral() {
        val completed = ProfileLogic.deferredProfile(null, 1L).copy(
            preferredName = "Asha",
            ageBand = AgeBand.AGE_55_64,
            welcomeComplete = true,
            profileDeferred = false
        )
        assertFalse(completed.profileDeferred)
        assertTrue(completed.prefersGentle)
        assertEquals(
            WelcomeDecision.SKIP,
            ProfileLogic.welcomeDecision(completed, false, 0)
        )
    }

    // ------------------------------------------ Age skip
    @Test
    fun ageSkipAssumesNothing() {
        // Skipping the age step stores UNSPECIFIED: standard gate
        // (no under-18 restriction invented, no adult claim stored),
        // no gentle-default assumption either.
        val skipped = UserProfile(ageBand = AgeBand.UNSPECIFIED, welcomeComplete = true)
        assertEquals(AgeGate.STANDARD, skipped.ageGate)
        assertFalse(skipped.prefersGentle)
        // Declaring under-18 afterwards still restricts (DPDP intact).
        val young = skipped.copy(ageBand = AgeBand.UNDER_18)
        assertEquals(AgeGate.UNDER_18_RESTRICTED, young.ageGate)
        assertTrue(young.prefersGentle)
    }

    // ------------------------------------------ Sit-now de-duplication
    @Test
    fun sitNowPicksAreSmallUniqueAndLedByToday() {
        val picks = ProfileLogic.sitNowPicks(
            Techniques.guided, profile = null, todayTechniqueId = "sitali"
        )
        assertEquals(6, picks.size)
        assertEquals("sitali", picks.first().id)
        assertEquals(picks.size, picks.map { it.id }.distinct().size)
        // The row is a shortcut only: far smaller than the full
        // catalogue the category shelves still list exactly once.
        assertTrue(picks.size < Techniques.guided.size)
        val shelved = BreatheCategory.entries.flatMap { category ->
            ProfileLogic.orderedTechniques(Techniques.guided, category, null)
        }
        assertEquals(
            Techniques.guided.map { it.id }.sorted(),
            shelved.map { it.id }.sorted()
        )
    }

    @Test
    fun sitNowPicksKeepEnergizingLastForGentleProfiles() {
        val elder = UserProfile(ageBand = AgeBand.AGE_65_PLUS, welcomeComplete = true)
        val picks = ProfileLogic.sitNowPicks(Techniques.guided, elder)
        val categories = picks.map { ProfileLogic.categoryOf(it.id) }
        val energizingAt = categories.indexOf(BreatheCategory.ENERGIZING)
        if (energizingAt >= 0) {
            assertTrue(
                "no non-Energizing pick may follow an Energizing one",
                categories.drop(energizingAt)
                    .all { it == BreatheCategory.ENERGIZING }
            )
        }
        // Gentle first pick leads with Foundations (the gentle
        // intention pick, long_deep, is a standalone fallback
        // technique outside the guided catalogue, so the shelf
        // head leads instead) — never an Energizing practice.
        assertEquals(
            BreatheCategory.FOUNDATIONS,
            ProfileLogic.categoryOf(picks.first().id)
        )
        assertFalse(picks.first().cautionGated)
    }

    // ------------------------------------------ Session chrome
    @Test
    fun chromeNeverAutoHidesWhilePausedOrForSteadyProfiles() {
        assertFalse(
            SessionPanelLogic.chromeMayAutoHide(panelOpen = false, paused = true)
        )
        assertFalse(
            SessionPanelLogic.chromeMayAutoHide(
                panelOpen = false, keepChromeVisible = true
            )
        )
        assertFalse(
            SessionPanelLogic.chromeMayAutoHide(
                panelOpen = true, paused = true, keepChromeVisible = true
            )
        )
        // Ordinary running session: auto-hide still applies.
        assertTrue(SessionPanelLogic.chromeMayAutoHide(panelOpen = false))
        assertTrue(
            SessionPanelLogic.chromeMayAutoHide(panelOpen = false, paused = false)
        )
    }
}
