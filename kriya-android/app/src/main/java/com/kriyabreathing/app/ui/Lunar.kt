package com.kriyabreathing.app.ui

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Full-moon detection for the Antar Naad banner (research §5.11). */
object Lunar {
    private const val SYNODIC = 29.530588853
    // A known new moon: 6 January 2000, ~18:14 UTC.
    private val EPOCH: LocalDate = LocalDate.of(2000, 1, 6)

    fun ageDays(date: LocalDate = LocalDate.now()): Double {
        val days = ChronoUnit.DAYS.between(EPOCH, date).toDouble()
        return days % SYNODIC
    }

    /** Full moon ≈ age 14.77; the banner shows within ±1.5 days of it. */
    fun isFullMoon(date: LocalDate = LocalDate.now()): Boolean {
        val age = ageDays(date)
        return age in 13.27..16.27
    }
}
