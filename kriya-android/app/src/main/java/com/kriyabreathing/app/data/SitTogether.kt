package com.kriyabreathing.app.data

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Sit Together — weekly live group sits (Manu's override of the panel's
 * parked item).
 *
 * How it works: at the scheduled hour, everyone who taps "Sit
 * together now" enters the same silence at the same wall-clock
 * moment — one shared sit, bowl at the threshold and at the return.
 * There is no chat, no video and no live room: the togetherness is
 * the shared hour itself. (A hosted live room would be a different
 * feature with moderation duties; it is not promised here.)
 *
 * UGC GATE (Go-Live R14/A10): synchronized silence exchanges no user
 * content, so no moderation surface exists today. Any future live
 * room, chat or shared-content feature MUST ship with content
 * filtering, in-app report, user blocking and a published contact
 * BEFORE it is enabled — enabling it without those is a release
 * blocker, not a fast-follow.
 */
object SitTogether {

    val ZONE: ZoneId = ZoneId.of("Asia/Kolkata")

    /** Length of the shared sit, in minutes. */
    const val SIT_MINUTES = 30

    /** The gathering window opens this many minutes before the sit. */
    const val GATHER_MINUTES = 5

    data class WeeklySit(val day: DayOfWeek, val time: LocalTime, val label: String)

    val schedule: List<WeeklySit> = listOf(
        WeeklySit(DayOfWeek.SUNDAY, LocalTime.of(6, 30), "Sunday dawn sit"),
        WeeklySit(DayOfWeek.WEDNESDAY, LocalTime.of(19, 30), "Wednesday evening sit")
    )

    data class NextSit(
        val sit: WeeklySit,
        val start: ZonedDateTime,
        val inProgress: Boolean
    ) {
        val end: ZonedDateTime get() = start.plusMinutes(SIT_MINUTES.toLong())
    }

    /** The next sit from [now] — or the one currently in progress. */
    fun nextSit(now: ZonedDateTime = ZonedDateTime.now(ZONE)): NextSit {
        val candidates = schedule.flatMap { sit ->
            listOf(-7L, 0L, 7L).map { weekOffset ->
                val date = nextDateFor(sit.day, now.toLocalDate())
                    .plusDays(weekOffset)
                NextSit(sit, ZonedDateTime.of(date, sit.time, ZONE), inProgress = false)
            }
        }
        val inProgress = candidates.firstOrNull {
            !now.isBefore(it.start) && now.isBefore(it.end)
        }
        if (inProgress != null) return inProgress.copy(inProgress = true)
        return candidates.filter { it.start.isAfter(now) }.minByOrNull { it.start }!!
    }

    private fun nextDateFor(day: DayOfWeek, from: LocalDate): LocalDate {
        var date = from
        while (date.dayOfWeek != day) date = date.plusDays(1)
        return date
    }

    /** Minutes of shared silence remaining if joining at [now]. */
    fun remainingMinutes(next: NextSit, now: ZonedDateTime = ZonedDateTime.now(ZONE)): Int {
        val seconds = Duration.between(now, next.end).seconds
        return maxOf(1, ((seconds + 59) / 60).toInt())
    }

    fun countdownText(next: NextSit, now: ZonedDateTime = ZonedDateTime.now(ZONE)): String {
        if (next.inProgress) return "We are sitting now — join the silence."
        val d = Duration.between(now, next.start)
        val days = d.toDays()
        val hours = d.toHours() % 24
        val minutes = d.toMinutes() % 60
        val seconds = d.seconds % 60
        return when {
            days > 0 -> "in $days day${if (days == 1L) "" else "s"}, $hours h $minutes min"
            hours > 0 -> "in $hours h $minutes min"
            minutes > 0 -> "in $minutes min $seconds sec"
            else -> "in $seconds sec — gather now"
        }
    }

    fun localDateTime(now: LocalDateTime): ZonedDateTime =
        now.atZone(ZoneId.systemDefault())
}
