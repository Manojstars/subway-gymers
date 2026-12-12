package com.kriyabreathing.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DayLogMathTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 12)

    @Test
    fun parseSerializeRoundTrip() {
        val raw = "2026-12-10:2:25;2026-12-12:1:10"
        val days = DayLogMath.parse(raw)
        assertEquals(2, days.size)
        assertEquals(2, days["2026-12-10"]?.sittings)
        assertEquals(25, days["2026-12-10"]?.minutes)
        assertEquals(raw, DayLogMath.serialize(days, today))
    }

    @Test
    fun parseToleratesGarbage() {
        assertTrue(DayLogMath.parse("").isEmpty())
        assertTrue(DayLogMath.parse("not-a-log").isEmpty())
        assertEquals(1, DayLogMath.parse("2026-12-12:1:5;junk").size)
    }

    @Test
    fun recordIncrementsToday() {
        val once = DayLogMath.record("", today, 600)
        val twice = DayLogMath.record(once, today, 300)
        val day = DayLogMath.parse(twice)["2026-12-12"]
        assertEquals(2, day?.sittings)
        assertEquals(15, day?.minutes)
    }

    @Test
    fun recordCapsAt120Days() {
        val old = today.minusDays(200)
        val raw = "$old:1:10"
        val updated = DayLogMath.record(raw, today, 60)
        assertFalse(DayLogMath.parse(updated).containsKey(old.toString()))
        assertTrue(DayLogMath.parse(updated).containsKey(today.toString()))
    }

    @Test
    fun lastDaysZeroFills() {
        val raw = DayLogMath.record("", today, 600)
        val days = DayLogMath.lastDays(raw, today, 14)
        assertEquals(14, days.size)
        assertEquals(today.minusDays(13), days.first().date)
        assertEquals(0, days.first().sittings)
        assertEquals(1, days.last().sittings)
    }

    @Test
    fun funnelD1AndD7() {
        val first = LocalDate.of(2026, 12, 1)
        var raw = DayLogMath.record("", first, 600)
        assertFalse(DayLogMath.d1Returned(DayLogMath.parse(raw), first))
        raw = DayLogMath.record(raw, first.plusDays(1), 600)
        assertTrue(DayLogMath.d1Returned(DayLogMath.parse(raw), first))
        assertFalse(DayLogMath.d7Returned(DayLogMath.parse(raw), first))
        // Day 6 counts toward the D7 window (weekly practitioners).
        raw = DayLogMath.record(raw, first.plusDays(6), 600)
        assertTrue(DayLogMath.d7Returned(DayLogMath.parse(raw), first))
    }

    @Test
    fun funnelCompute() {
        val first = LocalDate.of(2026, 12, 1)
        var raw = DayLogMath.record("", first, 600)
        raw = DayLogMath.record(raw, first.plusDays(1), 600)
        val stats = FunnelMath.compute(
            dayLogRaw = raw,
            firstSitAtMillis = 0L,
            sessionCount = 2,
            chainTaps = 3,
            lastSitDate = first.plusDays(1),
            today = first.plusDays(4)
        )
        assertTrue(stats.d1Returned)
        assertFalse(stats.d7Returned)
        assertEquals(3L, stats.daysSinceLastSit)
        assertEquals(2, stats.sessionCount)
    }
}
