package com.kriyabreathing.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v0.5.0: profile codec, welcome/migration decisions, age gate,
 *  greeting, and intention/age-based Breathe ordering. */
class ProfileLogicTest {

    // ------------------------------------------------------------ codec
    @Test
    fun codecRoundTrips() {
        val profile = UserProfile(
            preferredName = "Manu",
            ageBand = AgeBand.AGE_35_44,
            intention = Intention.CALM_MIND,
            googleSub = "sub-123",
            welcomeComplete = true,
            createdAtMillis = 42L
        )
        val decoded = ProfileCodec.decode(ProfileCodec.encode(profile))
        assertEquals(profile, decoded)
    }

    @Test
    fun codecHandlesBlankAndCorrupt() {
        assertNull(ProfileCodec.decode(null))
        assertNull(ProfileCodec.decode(""))
        assertNull(ProfileCodec.decode("not json"))
        val partial = ProfileCodec.decode("""{"name":"Asha"}""")
        assertNotNull(partial)
        assertEquals("Asha", partial!!.preferredName)
        assertEquals(AgeBand.UNSPECIFIED, partial.ageBand)
        assertNull(partial.intention)
    }

    // ------------------------------------------------- welcome decisions
    @Test
    fun freshInstallShowsWelcome() {
        assertEquals(
            WelcomeDecision.SHOW_WELCOME,
            ProfileLogic.welcomeDecision(null, legacyOnboardingComplete = false, totalSessions = 0)
        )
    }

    @Test
    fun upgradeWithHistoryShowsMigrationOnce() {
        assertEquals(
            WelcomeDecision.SHOW_MIGRATION,
            ProfileLogic.welcomeDecision(null, legacyOnboardingComplete = true, totalSessions = 0)
        )
        assertEquals(
            WelcomeDecision.SHOW_MIGRATION,
            ProfileLogic.welcomeDecision(null, legacyOnboardingComplete = false, totalSessions = 12)
        )
    }

    @Test
    fun completedProfileSkips() {
        val done = UserProfile(preferredName = "Manu", welcomeComplete = true)
        assertEquals(
            WelcomeDecision.SKIP,
            ProfileLogic.welcomeDecision(done, legacyOnboardingComplete = true, totalSessions = 3)
        )
    }

    @Test
    fun incompleteProfileResumesAsMigration() {
        val partial = UserProfile(preferredName = "Manu", welcomeComplete = false)
        assertEquals(
            WelcomeDecision.SHOW_MIGRATION,
            ProfileLogic.welcomeDecision(partial, legacyOnboardingComplete = true, totalSessions = 3)
        )
    }

    // --------------------------------------------------------- age gate
    @Test
    fun under18IsRestricted() {
        val teen = UserProfile(ageBand = AgeBand.UNDER_18)
        assertEquals(AgeGate.UNDER_18_RESTRICTED, teen.ageGate)
        assertTrue(teen.prefersGentle)
    }

    @Test
    fun adultsAndUnspecifiedAreStandard() {
        assertEquals(AgeGate.STANDARD, UserProfile(ageBand = AgeBand.AGE_18_24).ageGate)
        assertEquals(AgeGate.STANDARD, UserProfile(ageBand = AgeBand.UNSPECIFIED).ageGate)
        assertFalse(UserProfile(ageBand = AgeBand.AGE_25_34).prefersGentle)
        assertTrue(UserProfile(ageBand = AgeBand.AGE_65_PLUS).prefersGentle)
    }

    // ---------------------------------------------------------- greeting
    @Test
    fun greetingUsesNameAndTimeOfDay() {
        val manu = UserProfile(preferredName = "Manu")
        assertEquals("Good morning, Manu", ProfileLogic.greeting(7, manu))
        assertEquals("Good afternoon, Manu", ProfileLogic.greeting(13, manu))
        assertEquals("Good evening, Manu", ProfileLogic.greeting(19, manu))
        assertEquals("Good morning", ProfileLogic.greeting(7, UserProfile()))
        assertEquals("Welcome, Manu", ProfileLogic.welcomeLine(manu))
        assertEquals("Welcome", ProfileLogic.welcomeLine(UserProfile()))
    }

    // ---------------------------------------------------------- ordering
    @Test
    fun everyGuidedTechniqueHasACategory() {
        Techniques.guided.forEach { t ->
            assertNotNull(ProfileLogic.categoryOf(t.id))
        }
        assertEquals(BreatheCategory.FOUNDATIONS, ProfileLogic.categoryOf("hong_sau"))
        assertEquals(BreatheCategory.ENERGIZING, ProfileLogic.categoryOf("breath_of_fire"))
        assertEquals(BreatheCategory.STILLNESS, ProfileLogic.categoryOf("silence"))
    }

    @Test
    fun categoryOrderFollowsIntention() {
        val calm = UserProfile(intention = Intention.CALM_MIND)
        assertEquals(BreatheCategory.STILLNESS, ProfileLogic.categoryOrder(calm).first())
        val learn = UserProfile(intention = Intention.LEARN_PATH)
        assertEquals(BreatheCategory.FOUNDATIONS, ProfileLogic.categoryOrder(learn).first())
        val deeper = UserProfile(intention = Intention.DEEPER_MEDITATION)
        assertEquals(BreatheCategory.DEEPENING, ProfileLogic.categoryOrder(deeper).first())
    }

    @Test
    fun gentleProfilesMeetEnergizingLast() {
        val elder = UserProfile(ageBand = AgeBand.AGE_55_64, intention = Intention.DAILY_DISCIPLINE)
        assertEquals(BreatheCategory.ENERGIZING, ProfileLogic.categoryOrder(elder).last())
        val teen = UserProfile(ageBand = AgeBand.UNDER_18, intention = Intention.CALM_MIND)
        assertEquals(BreatheCategory.ENERGIZING, ProfileLogic.categoryOrder(teen).last())
    }

    @Test
    fun gentleOrderingPutsCautionLastAndShortFirst() {
        val elder = UserProfile(ageBand = AgeBand.AGE_65_PLUS)
        val energizing = ProfileLogic.orderedTechniques(
            Techniques.guided, BreatheCategory.ENERGIZING, elder
        )
        val firstCaution = energizing.indexOfFirst { it.cautionGated }
        if (firstCaution >= 0) {
            assertTrue(energizing.drop(firstCaution).all { it.cautionGated })
        }
    }

    @Test
    fun gentleDefaultMinutesAreShorterOrEqual() {
        val elder = UserProfile(ageBand = AgeBand.AGE_55_64)
        Techniques.guided.forEach { t ->
            assertTrue(ProfileLogic.defaultMinutesFor(t, elder) <= t.defaultMinutes)
        }
        val adult = UserProfile(ageBand = AgeBand.AGE_25_34)
        Techniques.guided.forEach { t ->
            assertEquals(t.defaultMinutes, ProfileLogic.defaultMinutesFor(t, adult))
        }
    }

    @Test
    fun intentionPickShapesTodaysSitting() {
        assertEquals("sitali", ProfileLogic.intentionPick(UserProfile(intention = Intention.CALM_MIND)).first)
        assertEquals("eight_stroke", ProfileLogic.intentionPick(UserProfile(intention = Intention.DAILY_DISCIPLINE)).first)
        assertEquals("long_deep", ProfileLogic.intentionPick(UserProfile(ageBand = AgeBand.AGE_65_PLUS)).first)
        assertEquals("hong_sau", ProfileLogic.intentionPick(null).first)
    }

    @Test
    fun sevenDayAverageIsGentleMath() {
        val days = (1..7).map {
            DayStat(java.time.LocalDate.of(2026, 12, it), sittings = 1, minutes = 10)
        }
        assertEquals(10.0, DayLogMath.sevenDayAverageMinutes(days), 0.001)
        assertEquals(0.0, DayLogMath.sevenDayAverageMinutes(emptyList()), 0.001)
    }
}
