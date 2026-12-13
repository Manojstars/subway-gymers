package com.kriyabreathing.app.data

/**
 * The Satsang Library (Manu's override of the panel's parked item): a
 * browsable, data-driven catalogue designed to grow to mega-library
 * scale with our own content only. Adding an entry later is one line:
 * append a [LibraryEntry] to [Library.entries] (or a technique/talk to
 * its source list) and it appears in browse, filter and search.
 */
enum class LibraryCategory(val title: String) {
    GUIDED("Guided Kriyas"),
    SILENT("Silent Sits"),
    TALKS("Talks & Satsang"),
    POSTURE("Posture & Preparation"),
    ROUTINES("Routines")
}

sealed interface LibraryAction {
    data class Session(val techniqueId: String, val minutes: Int) : LibraryAction
    data class SilenceSit(val theme: SilenceTheme, val minutes: Int) : LibraryAction
    data class TalkAction(val talkId: String) : LibraryAction
    data class PostureClass(val techniqueId: String) : LibraryAction
    data class RoutineAction(val routine: SavedRoutine) : LibraryAction
}

data class LibraryEntry(
    val id: String,
    val title: String,
    val category: LibraryCategory,
    val minutes: Int,
    val description: String,
    val action: LibraryAction,
    val premium: Boolean = false
)

/** A themed silent sit: one line to rest attention on. */
data class SilenceTheme(val name: String, val line: String)

object Library {

    val silenceThemes: List<SilenceTheme> = listOf(
        SilenceTheme(
            "Peace",
            "Rest in the peace that was always here, beneath every passing thought."
        ),
        SilenceTheme(
            "Light",
            "Let attention rest between the eyebrows, where the inner light gathers."
        ),
        SilenceTheme(
            "Expansion",
            "Let awareness widen — from this breath, to the room, to the whole sky."
        ),
        SilenceTheme(
            "Healing",
            "Breathe gently into whatever hurts, and let stillness do its quiet work."
        )
    )

    val entries: List<LibraryEntry> = buildList {
        // Guided Kriyas — every technique, at its standard length.
        Techniques.guided.forEach { t ->
            add(
                LibraryEntry(
                    id = "guided-${t.id}",
                    title = t.name,
                    category = LibraryCategory.GUIDED,
                    minutes = t.defaultMinutes,
                    description = t.tagline,
                    action = LibraryAction.Session(t.id, t.defaultMinutes),
                    premium = PremiumGate.isLocked(t)
                )
            )
        }
        // Silent Sits — plain silence plus the four themes, short and long.
        add(
            LibraryEntry(
                id = "silent-plain",
                title = "Sit in Silence",
                category = LibraryCategory.SILENT,
                minutes = 10,
                description = "Silent Dhyana — sit with Babaji",
                action = LibraryAction.Session("silence", 10)
            )
        )
        silenceThemes.forEach { theme ->
            add(
                LibraryEntry(
                    id = "silent-${theme.name.lowercase()}-10",
                    title = "Silence · ${theme.name}",
                    category = LibraryCategory.SILENT,
                    minutes = 10,
                    description = theme.line,
                    action = LibraryAction.SilenceSit(theme, 10)
                )
            )
            add(
                LibraryEntry(
                    id = "silent-${theme.name.lowercase()}-30",
                    title = "Silence · ${theme.name} (deep)",
                    category = LibraryCategory.SILENT,
                    minutes = 30,
                    description = theme.line,
                    action = LibraryAction.SilenceSit(theme, 30),
                    premium = true
                )
            )
        }
        // Talks & Satsang — the Teachings, listen + transcript.
        // The 3 original Teachings talks are the free shelf; the
        // narrated library is Premium (audit H2: gate matches claim).
        Talks.all.forEach { talk ->
            add(
                LibraryEntry(
                    id = "talk-${talk.id}",
                    title = talk.title,
                    category = LibraryCategory.TALKS,
                    minutes = talk.minutes,
                    description = "${talk.series} · listen or read the transcript",
                    action = LibraryAction.TalkAction(talk.id),
                    premium = !talk.isFreeShelf
                )
            )
        }
        // Posture & Preparation classes — step-by-step cards per technique.
        Techniques.guided.forEach { t ->
            add(
                LibraryEntry(
                    id = "posture-${t.id}",
                    title = "Posture & preparation · ${t.name}",
                    category = LibraryCategory.POSTURE,
                    minutes = 3,
                    description = "Sit well before you begin — spine, hands, safety.",
                    action = LibraryAction.PostureClass(t.id)
                )
            )
        }
        // Routines — the curated arcs.
        Routines.curated.forEach { routine ->
            add(
                LibraryEntry(
                    id = "routine-${routine.name.lowercase().replace(" ", "-")}",
                    title = routine.name,
                    category = LibraryCategory.ROUTINES,
                    minutes = Routines.totalMinutes(routine),
                    description = Routines.describe(routine),
                    action = LibraryAction.RoutineAction(routine)
                )
            )
        }
    }

    fun filter(
        category: LibraryCategory?,
        maxMinutes: Int?,
        minMinutes: Int?,
        query: String
    ): List<LibraryEntry> = entries.filter { e ->
        (category == null || e.category == category) &&
            (maxMinutes == null || e.minutes <= maxMinutes) &&
            (minMinutes == null || e.minutes >= minMinutes) &&
            (query.isBlank() || e.title.contains(query, ignoreCase = true) ||
                e.description.contains(query, ignoreCase = true))
    }

    /** Talks of one series as library entries (series shelves). */
    fun talkEntries(series: String): List<LibraryEntry> =
        entries.filter { it.category == LibraryCategory.TALKS && it.description.startsWith(series) }

    /**
     * "This week in the lineage" (Sacred Calendar): entries for the
     * observances of the week containing [date], mapped to their
     * sessions and talks. Empty when the week holds no observance.
     */
    fun thisWeekEntries(date: java.time.LocalDate): List<LibraryEntry> =
        SacredCalendar.thisWeek(date).mapNotNull { event ->
            val tech = event.techniqueId?.let { id ->
                runCatching { Techniques.byIdOrSilence(id) }.getOrNull()
            }
            when {
                tech != null -> LibraryEntry(
                    id = "calendar-${event.id}",
                    title = "${event.name} · ${tech.name}",
                    category = if (tech.id == "silence") LibraryCategory.SILENT else LibraryCategory.GUIDED,
                    minutes = tech.defaultMinutes,
                    description = event.note,
                    action = LibraryAction.Session(tech.id, tech.defaultMinutes),
                    premium = tech.id != "silence" && PremiumGate.isLocked(tech)
                )
                event.talkId != null -> LibraryEntry(
                    id = "calendar-${event.id}",
                    title = event.name,
                    category = LibraryCategory.TALKS,
                    minutes = Talks.byId(event.talkId)?.minutes ?: 9,
                    description = event.note,
                    action = LibraryAction.TalkAction(event.talkId)
                )
                else -> null
            }
        }
}
