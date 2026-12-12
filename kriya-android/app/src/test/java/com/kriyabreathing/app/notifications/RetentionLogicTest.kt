package com.kriyabreathing.app.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime

class RetentionLogicTest {

    private val dayMs = 24L * 60 * 60 * 1000
    private val now = 1_800_000_000_000L

    @Test
    fun winbackAfterThreeDayLapse() {
        assertTrue(
            WinbackLogic.shouldSend(now, now - 3 * dayMs, 0L, sessionCount = 5, remindersEnabled = true)
        )
        assertFalse(
            WinbackLogic.shouldSend(now, now - 2 * dayMs, 0L, sessionCount = 5, remindersEnabled = true)
        )
    }

    @Test
    fun winbackAtMostOnceAWeek() {
        assertFalse(
            WinbackLogic.shouldSend(now, now - 10 * dayMs, now - 6 * dayMs, 5, true)
        )
        assertTrue(
            WinbackLogic.shouldSend(now, now - 10 * dayMs, now - 7 * dayMs, 5, true)
        )
    }

    @Test
    fun winbackNeverToNewOrOptedOut() {
        assertFalse(WinbackLogic.shouldSend(now, 0L, 0L, sessionCount = 0, remindersEnabled = true))
        assertFalse(
            WinbackLogic.shouldSend(now, now - 10 * dayMs, 0L, sessionCount = 5, remindersEnabled = false)
        )
    }

    @Test
    fun nextSunday19FromWednesday() {
        // 2026-12-09 is a Wednesday.
        val from = LocalDateTime.of(2026, 12, 9, 10, 0)
        val delay = ReminderScheduler.millisUntilNextSunday19(from)
        val target = from.plusNanos(delay * 1_000_000)
        assertEquals(DayOfWeek.SUNDAY, target.dayOfWeek)
        assertEquals(19, target.hour)
        assertEquals(13, target.dayOfMonth)
    }

    @Test
    fun nextSunday19RollsPastSundayEvening() {
        // Sunday 2026-12-13 20:00 is past this week's slot.
        val from = LocalDateTime.of(2026, 12, 13, 20, 0)
        val delay = ReminderScheduler.millisUntilNextSunday19(from)
        val target = from.plusNanos(delay * 1_000_000)
        assertEquals(DayOfWeek.SUNDAY, target.dayOfWeek)
        assertEquals(20, target.dayOfMonth)
        assertTrue(delay > 0)
    }
}
