package com.kriyabreathing.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v0.5.0 IA guard: every v0.4.0 screen maps into exactly one of
 * Breathe / Learn / Connect (or a global surface). If a route is
 * added without a section, or a section loses a screen, this fails.
 */
class IaMappingTest {

    private val expectedRoutes = setOf(
        // Breathe
        "Breathe", "Detail", "Caution", "Silence", "Routines",
        "Sankalpa", "Plan", "Info",
        // Learn
        "Learn", "LessonDetail", "TalkDetail", "PostureClass",
        "Calendar", "AskKb",
        // Kriya Talk (v0.6.0)
        "KriyaTalkShelf", "TalkWithKriyaba", "KriyaTalkPlayer",
        // Connect
        "Connect", "SitTogether", "Library", "Diary", "Stats", "Presence",
        // Global
        "Session", "Complete", "Paywall", "Settings", "Account", "Welcome"
    )

    @Test
    fun everyRouteIsMapped() {
        assertEquals(expectedRoutes, IaMap.routes.keys)
    }

    @Test
    fun threeSectionsArePopulated() {
        val bySection = IaMap.routes.values.groupingBy { it }.eachCount()
        assertTrue((bySection[AppSection.BREATHE] ?: 0) >= 8)
        assertTrue((bySection[AppSection.LEARN] ?: 0) >= 6)
        assertTrue((bySection[AppSection.CONNECT] ?: 0) >= 6)
    }

    @Test
    fun keyScreensLandInTheirSections() {
        assertEquals(AppSection.BREATHE, IaMap.sectionOf("Silence"))
        assertEquals(AppSection.BREATHE, IaMap.sectionOf("Routines"))
        assertEquals(AppSection.BREATHE, IaMap.sectionOf("Sankalpa"))
        assertEquals(AppSection.LEARN, IaMap.sectionOf("LessonDetail"))
        assertEquals(AppSection.LEARN, IaMap.sectionOf("TalkDetail"))
        assertEquals(AppSection.LEARN, IaMap.sectionOf("Calendar"))
        assertEquals(AppSection.LEARN, IaMap.sectionOf("AskKb"))
        assertEquals(AppSection.LEARN, IaMap.sectionOf("PostureClass"))
        assertEquals(AppSection.LEARN, IaMap.sectionOf("KriyaTalkShelf"))
        assertEquals(AppSection.LEARN, IaMap.sectionOf("TalkWithKriyaba"))
        assertEquals(AppSection.LEARN, IaMap.sectionOf("KriyaTalkPlayer"))
        assertEquals(AppSection.CONNECT, IaMap.sectionOf("SitTogether"))
        assertEquals(AppSection.CONNECT, IaMap.sectionOf("Library"))
        assertEquals(AppSection.CONNECT, IaMap.sectionOf("Diary"))
        assertEquals(AppSection.CONNECT, IaMap.sectionOf("Stats"))
        assertEquals(AppSection.CONNECT, IaMap.sectionOf("Presence"))
        assertEquals(AppSection.GLOBAL, IaMap.sectionOf("Session"))
        assertEquals(AppSection.GLOBAL, IaMap.sectionOf("Paywall"))
        assertEquals(AppSection.GLOBAL, IaMap.sectionOf("Settings"))
    }
}
