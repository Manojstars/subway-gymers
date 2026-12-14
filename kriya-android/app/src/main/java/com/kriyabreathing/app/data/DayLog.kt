package com.kriyabreathing.app.data

import java.time.LocalDate

/**
 * Pure day-log math behind the gentle 7/14-day view and the retention
 * funnel. Extracted from Prefs (v0.2.0) so it is unit-testable on the
 * JVM with no Android dependencies. Storage format is unchanged:
 * "yyyy-MM-dd:sittings:minutes;..." capped at the last 120 days.
 */
object DayLogMath {

    const val RETENTION_DAYS = 120L

    fun parse(raw: String): Map<String, DayStat> {
        if (raw.isBlank()) return emptyMap()
        return raw.split(";").mapNotNull { part ->
            val bits = part.split(":")
            if (bits.size != 3) return@mapNotNull null
            runCatching {
                DayStat(LocalDate.parse(bits[0]), bits[1].toInt(), bits[2].toInt())
            }.getOrNull()
        }.associateBy { it.date.toString() }
    }

    fun serialize(days: Map<String, DayStat>, today: LocalDate): String {
        val cutoff = today.minusDays(RETENTION_DAYS)
        return days.values
            .filter { !it.date.isBefore(cutoff) }
            .sortedBy { it.date }
            .joinToString(";") { "${it.date}:${it.sittings}:${it.minutes}" }
    }

    /** Returns the new serialized log after one sitting of [seconds]. */
    fun record(raw: String, today: LocalDate, seconds: Int): String {
        val days = parse(raw).toMutableMap()
        val key = today.toString()
        val prev = days[key]
        days[key] = DayStat(
            today,
            (prev?.sittings ?: 0) + 1,
            (prev?.minutes ?: 0) + (seconds / 60)
        )
        return serialize(days, today)
    }

    /** Last [count] days ending [today], oldest first, zero-filled. */
    fun lastDays(raw: String, today: LocalDate, count: Int): List<DayStat> {
        val days = parse(raw)
        return (count - 1 downTo 0).map { back ->
            val d = today.minusDays(back.toLong())
            days[d.toString()] ?: DayStat(d, 0, 0)
        }
    }

    /** Gentle 7-day rolling average of practice minutes per day. */
    fun sevenDayAverageMinutes(days: List<DayStat>): Double {
        val last7 = days.takeLast(7)
        if (last7.isEmpty()) return 0.0
        return last7.sumOf { it.minutes }.toDouble() / last7.size
    }

    fun satOn(days: Map<String, DayStat>, date: LocalDate): Boolean =
        (days[date.toString()]?.sittings ?: 0) > 0

    /**
     * Retention funnel flags, computed (never stored) from the day log.
     * D1: practised on the day after the first sitting.
     * D7: practised on day 7 after the first sitting (window day 6–8,
     * so a weekly practitioner still counts as returned).
     */
    fun d1Returned(days: Map<String, DayStat>, firstSitDate: LocalDate?): Boolean {
        if (firstSitDate == null) return false
        return satOn(days, firstSitDate.plusDays(1))
    }

    fun d7Returned(days: Map<String, DayStat>, firstSitDate: LocalDate?): Boolean {
        if (firstSitDate == null) return false
        return (6L..8L).any { satOn(days, firstSitDate.plusDays(it)) }
    }

    /** Whole days between the last sitting and [today]; null if never sat. */
    fun daysSinceLastSit(lastSitDate: LocalDate?, today: LocalDate): Long? {
        if (lastSitDate == null) return null
        return java.time.temporal.ChronoUnit.DAYS.between(lastSitDate, today)
    }
}

/** Retention funnel snapshot exposed to growth/UI slices. */
data class FunnelStats(
    val firstSitAtMillis: Long,
    val sessionCount: Int,
    val chainTaps: Int,
    val d1Returned: Boolean,
    val d7Returned: Boolean,
    val lastSitDate: LocalDate?,
    val daysSinceLastSit: Long?
)

/** Pure funnel computation, shared by Prefs and unit tests. */
object FunnelMath {
    fun compute(
        dayLogRaw: String,
        firstSitAtMillis: Long,
        sessionCount: Int,
        chainTaps: Int,
        lastSitDate: LocalDate?,
        today: LocalDate
    ): FunnelStats {
        val days = DayLogMath.parse(dayLogRaw)
        val firstDate = if (firstSitAtMillis > 0) {
            java.time.Instant.ofEpochMilli(firstSitAtMillis)
                .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
        } else {
            days.values.minByOrNull { it.date }?.date
        }
        return FunnelStats(
            firstSitAtMillis = firstSitAtMillis,
            sessionCount = sessionCount,
            chainTaps = chainTaps,
            d1Returned = DayLogMath.d1Returned(days, firstDate),
            d7Returned = DayLogMath.d7Returned(days, firstDate),
            lastSitDate = lastSitDate,
            daysSinceLastSit = DayLogMath.daysSinceLastSit(lastSitDate, today)
        )
    }
}
