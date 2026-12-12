package com.kriyabreathing.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

class SitTogetherTest {

    private fun at(date: LocalDate, time: LocalTime): ZonedDateTime =
        ZonedDateTime.of(date, time, SitTogether.ZONE)

    @Test
    fun wednesdayBeforeEveningSit() {
        // 2026-12-09 is a Wednesday.
        val wed = LocalDate.of(2026, 12, 9)
        assertEquals(DayOfWeek.WEDNESDAY, wed.dayOfWeek)
        val next = SitTogether.nextSit(at(wed, LocalTime.of(18, 0)))
        assertEquals(DayOfWeek.WEDNESDAY, next.sit.day)
        assertEquals(LocalTime.of(19, 30), next.start.toLocalTime())
        assertFalse(next.inProgress)
    }

    @Test
    fun sundayDawnInProgress() {
        // 2026-12-13 is a Sunday; 06:40 is inside the 06:30 sit.
        val sun = LocalDate.of(2026, 12, 13)
        assertEquals(DayOfWeek.SUNDAY, sun.dayOfWeek)
        val next = SitTogether.nextSit(at(sun, LocalTime.of(6, 40)))
        assertTrue(next.inProgress)
        assertEquals("We are sitting now — join the silence.", SitTogether.countdownText(next, at(sun, LocalTime.of(6, 40))))
        assertEquals(20, SitTogether.remainingMinutes(next, at(sun, LocalTime.of(6, 40))))
    }

    @Test
    fun afterWednesdaySitRollsToSunday() {
        val wed = LocalDate.of(2026, 12, 9)
        val next = SitTogether.nextSit(at(wed, LocalTime.of(21, 0)))
        assertEquals(DayOfWeek.SUNDAY, next.sit.day)
        assertEquals(LocalDate.of(2026, 12, 13), next.start.toLocalDate())
    }

    @Test
    fun countdownTextFormats() {
        val wed = LocalDate.of(2026, 12, 9)
        val next = SitTogether.nextSit(at(wed, LocalTime.of(18, 0)))
        assertEquals("in 1 h 30 min", SitTogether.countdownText(next, at(wed, LocalTime.of(18, 0))))
    }
}
