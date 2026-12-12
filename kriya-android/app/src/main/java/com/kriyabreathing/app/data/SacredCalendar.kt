package com.kriyabreathing.app.data

import java.time.LocalDate
import java.time.ZoneOffset
import java.time.ZonedDateTime

/** Kinds of sacred-calendar observance. */
enum class CalendarKind { EKADASHI, PURNIMA, AMAVASYA, FESTIVAL, GURU_DAY }

/**
 * One observance mapped to app content. [approximate] is true for
 * lunar-computed and panchang-dependent dates, which may differ by
 * a day from a local panchang — the UI must show that honesty.
 */
data class CalendarEvent(
    val id: String,
    val date: LocalDate,
    val name: String,
    val kind: CalendarKind,
    val techniqueId: String?,
    val lessonId: String?,
    val talkId: String?,
    val note: String,
    val approximate: Boolean
)

/**
 * The Sacred Calendar (v0.2.0): the app breathes with the year.
 *
 * Ekadashi, Purnima and Amavasya are computed from the moon's age
 * (synodic month from the 2000-01-06 new moon; tithi = age / 30th
 * of the synodic month). This is an approximation — real tithi
 * depends on sunrise and location — so computed events carry
 * [CalendarEvent.approximate] = true and a "verify with your local
 * panchang" note. Festivals and guru days are fixed dates for
 * 2026–2027 (Navaratri/Mahashivratri/Guru Purnima also approximate).
 * The same events ship in assets/content/calendar.json for the web.
 */
object SacredCalendar {

    private const val SYNODIC_DAYS = 29.530588853
    private val NEW_MOON_EPOCH: ZonedDateTime =
        ZonedDateTime.of(2000, 1, 6, 18, 14, 0, 0, ZoneOffset.UTC)

    /** Moon age in days (0 = new moon) at noon UTC of [date]. */
    fun moonAge(date: LocalDate): Double {
        val at = date.atTime(12, 0).atZone(ZoneOffset.UTC)
        val days = (at.toEpochSecond() - NEW_MOON_EPOCH.toEpochSecond()) / 86_400.0
        val age = days % SYNODIC_DAYS
        return if (age < 0) age + SYNODIC_DAYS else age
    }

    /** Approximate lunar tithi 1..30 (11 and 26 are Ekadashi, 15 Purnima, 30 Amavasya). */
    fun tithi(date: LocalDate): Int =
        (moonAge(date) / (SYNODIC_DAYS / 30.0)).toInt() + 1

    private data class FixedEvent(
        val month: Int, val day: Int, val year: Int?,
        val name: String, val kind: CalendarKind,
        val techniqueId: String?, val lessonId: String?, val talkId: String?,
        val note: String, val approximate: Boolean
    )

    private val fixedEvents = listOf(
        FixedEvent(1, 5, null, "Yogananda Jayanti — birth of Paramahansa Yogananda", CalendarKind.GURU_DAY,
            "hong_sau", "lineage-4-yogananda", null,
            "The day Yogananda was born in Gorakhpur, 1893. Practise Hong-Sau, the technique he gave whole to the world.", false),
        FixedEvent(3, 7, null, "Yogananda Mahasamadhi", CalendarKind.GURU_DAY,
            "silence", "lineage-4-yogananda", null,
            "The day Yogananda left the body in Los Angeles, 1952. Sit in silence with his teaching.", false),
        FixedEvent(3, 9, null, "Sri Yukteswar Mahasamadhi", CalendarKind.GURU_DAY,
            "silence", "lineage-3-yukteswar", "yukteswar-the-holy-science",
            "The day Sri Yukteswar left the body at Puri, 1936.", false),
        FixedEvent(5, 10, null, "Sri Yukteswar Jayanti", CalendarKind.GURU_DAY,
            "meditation_basics", "lineage-3-yukteswar", "yukteswar-the-holy-science",
            "Birth of Sri Yukteswar, 1855. Read a page of The Holy Science and sit.", false),
        FixedEvent(9, 26, null, "Lahiri Mahasaya Mahasamadhi", CalendarKind.GURU_DAY,
            "silence", "lineage-2-lahiri", "lahiri-the-householder-teacher",
            "The day Lahiri Mahasaya left the body, 1895.", false),
        FixedEvent(9, 30, null, "Lahiri Mahasaya Jayanti", CalendarKind.GURU_DAY,
            "om_japa_chakras", "lineage-2-lahiri", "lahiri-the-householder-teacher",
            "Birth of Lahiri Mahasaya, 1828. Practise Om Japa in the Chakras, from his tradition's published sources.", false),
        FixedEvent(2, 15, 2026, "Mahashivratri", CalendarKind.FESTIVAL,
            "silence", "spine-7-silence-and-paravastha", null,
            "The great night of Shiva. A long silent sit, or Om Japa, in the evening. Date follows the common panchang; verify locally.", true),
        FixedEvent(3, 6, 2027, "Mahashivratri", CalendarKind.FESTIVAL,
            "silence", "spine-7-silence-and-paravastha", null,
            "The great night of Shiva. A long silent sit, or Om Japa, in the evening. Date follows the common panchang; verify locally.", true),
        FixedEvent(3, 19, 2026, "Chaitra Navaratri begins — nine nights of practice", CalendarKind.FESTIVAL,
            "kirtan_kriya", "core-7-mantra-breaths", null,
            "Nine evenings of Kirtan Kriya, building from 11 minutes. Dates follow the common panchang; verify locally.", true),
        FixedEvent(3, 8, 2027, "Chaitra Navaratri begins — nine nights of practice", CalendarKind.FESTIVAL,
            "kirtan_kriya", "core-7-mantra-breaths", null,
            "Nine evenings of Kirtan Kriya, building from 11 minutes. Dates follow the common panchang; verify locally.", true),
        FixedEvent(10, 11, 2026, "Sharad Navaratri begins — nine nights of practice", CalendarKind.FESTIVAL,
            "kirtan_kriya", "core-7-mantra-breaths", null,
            "Nine evenings of Kirtan Kriya, building from 11 minutes. Dates follow the common panchang; verify locally.", true),
        FixedEvent(9, 30, 2027, "Sharad Navaratri begins — nine nights of practice", CalendarKind.FESTIVAL,
            "kirtan_kriya", "core-7-mantra-breaths", null,
            "Nine evenings of Kirtan Kriya, building from 11 minutes. Dates follow the common panchang; verify locally.", true),
        FixedEvent(7, 29, 2026, "Guru Purnima — remembrance of the Gurus", CalendarKind.GURU_DAY,
            "silence", "foundations-5-the-lineage", "the-master-who-watches-over-kriya",
            "The full moon of the Gurus. Sit with Babaji, Lahiri, Yukteswar and Yogananda in remembrance. Approximate — the full-moon day.", true),
        FixedEvent(7, 18, 2027, "Guru Purnima — remembrance of the Gurus", CalendarKind.GURU_DAY,
            "silence", "foundations-5-the-lineage", "the-master-who-watches-over-kriya",
            "The full moon of the Gurus. Sit with Babaji, Lahiri, Yukteswar and Yogananda in remembrance. Approximate — the full-moon day.", true)
    )

    /** All observances in [year] (lunar computed + fixed), date order. */
    fun eventsInYear(year: Int): List<CalendarEvent> {
        val out = mutableListOf<CalendarEvent>()
        fixedEvents.filter { it.year == null || it.year == year }.forEachIndexed { i, f ->
            val date = LocalDate.of(year, f.month, f.day)
            out += CalendarEvent(
                id = "cal-$date-${f.kind.name.lowercase()}-$i",
                date = date, name = f.name, kind = f.kind,
                techniqueId = f.techniqueId, lessonId = f.lessonId, talkId = f.talkId,
                note = f.note, approximate = f.approximate
            )
        }
        var day = LocalDate.of(year, 1, 1)
        var prevTithi: Int? = null
        while (day.year == year) {
            val t = tithi(day)
            if (t != prevTithi) {
                when (t) {
                    11, 26 -> out += CalendarEvent(
                        id = "cal-$day-ekadashi", date = day, name = "Ekadashi",
                        kind = CalendarKind.EKADASHI, techniqueId = "hong_sau",
                        lessonId = "spine-7-silence-and-paravastha", talkId = null,
                        note = "The eleventh lunar day — traditionally a day of fasting and inwardness. A Hong-Sau sit, and an early night. Computed from the moon's age; may differ by a day from your local panchang.",
                        approximate = true
                    )
                    15 -> out += CalendarEvent(
                        id = "cal-$day-purnima", date = day, name = "Purnima — Full Moon",
                        kind = CalendarKind.PURNIMA, techniqueId = "antar_naad",
                        lessonId = "spine-1-antar-naad", talkId = null,
                        note = "The full-moon night: Antar Naad, the practice the tradition never skips on a full moon. Computed from the moon's age; may differ by a day from your local panchang.",
                        approximate = true
                    )
                    30 -> out += CalendarEvent(
                        id = "cal-$day-amavasya", date = day, name = "Amavasya — New Moon",
                        kind = CalendarKind.AMAVASYA, techniqueId = "silence",
                        lessonId = "spine-7-silence-and-paravastha", talkId = null,
                        note = "The dark-moon night: a quiet silent sit, and rest. Computed from the moon's age; may differ by a day from your local panchang.",
                        approximate = true
                    )
                }
            }
            prevTithi = t
            day = day.plusDays(1)
        }
        return out.sortedBy { it.date }
    }

    /** Observances between [from] and [to] inclusive (may span years). */
    fun eventsBetween(from: LocalDate, to: LocalDate): List<CalendarEvent> =
        (from.year..to.year).flatMap { eventsInYear(it) }
            .filter { !it.date.isBefore(from) && !it.date.isAfter(to) }
            .sortedBy { it.date }

    /** Observances of the ISO week (Mon–Sun) containing [date] — Home "this week" API. */
    fun thisWeek(date: LocalDate = LocalDate.now()): List<CalendarEvent> {
        val monday = date.minusDays((date.dayOfWeek.value - 1).toLong())
        return eventsBetween(monday, monday.plusDays(6))
    }

    /** Next [days] days of observances from [from] (calendar screen API). */
    fun upcoming(days: Int = 30, from: LocalDate = LocalDate.now()): List<CalendarEvent> =
        eventsBetween(from, from.plusDays((days - 1).coerceAtLeast(0).toLong()))

    /** First observance of [date], or null on ordinary days (Home hint API). */
    fun todayHint(date: LocalDate = LocalDate.now()): CalendarEvent? =
        today(date).firstOrNull()

    /** Today's observances (empty on ordinary days). */
    fun today(date: LocalDate = LocalDate.now()): List<CalendarEvent> =
        eventsBetween(date, date)

    /** The next observance on or after [date], looking up to 40 days ahead. */
    fun nextEvent(date: LocalDate = LocalDate.now()): CalendarEvent? =
        eventsBetween(date, date.plusDays(40)).firstOrNull()

    /** True when [date] is (approximately) a full-moon day. */
    fun isFullMoon(date: LocalDate): Boolean = tithi(date) == 15

    /** True when [date] is (approximately) an Ekadashi. */
    fun isEkadashi(date: LocalDate): Boolean = tithi(date) == 11 || tithi(date) == 26
}
