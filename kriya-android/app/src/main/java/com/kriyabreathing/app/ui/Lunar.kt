package com.kriyabreathing.app.ui

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Lunar calculations for the Antar Naad banner (v0.2.0). Sacred Calendar data lives in data/SacredCalendar.kt. */
object Lunar {
    private const val SYNODIC = 29.530588853
    private val EPOCH: LocalDate = LocalDate.of(2000, 1, 6) // known new moon

    fun ageDays(date: LocalDate = LocalDate.now()): Double {
        val days = ChronoUnit.DAYS.between(EPOCH, date).toDouble()
        val mod = days % SYNODIC
        return if (mod < 0) mod + SYNODIC else mod
    }

    /** Full moon ≈ age 14.77; the banner shows within ±1.5 days of it. */
    fun isFullMoon(date: LocalDate = LocalDate.now()): Boolean = ageDays(date) in 13.27..16.27
    fun isNewMoon(date: LocalDate = LocalDate.now()): Boolean {
        val age = ageDays(date); return age < 1.5 || age > SYNODIC - 1.5
    }

    /** Tithi 1..30 (1 = Shukla Pratipada … 15 = Purnima, 30 = Amavasya). */
    fun tithi(date: LocalDate = LocalDate.now()): Int =
        ((ageDays(date) / SYNODIC * 30).toInt() + 1).coerceIn(1, 30)

    fun isEkadashi(date: LocalDate = LocalDate.now()): Boolean = tithi(date) == 11 || tithi(date) == 26
    fun isPurnima(date: LocalDate = LocalDate.now()): Boolean = tithi(date) == 15
    fun isAmavasya(date: LocalDate = LocalDate.now()): Boolean = tithi(date) == 30
    fun illumination(date: LocalDate = LocalDate.now()): Float {
        val phase = ageDays(date) / SYNODIC
        return ((1 - kotlin.math.cos(2 * Math.PI * phase)) / 2).toFloat()
    }
}

