package com.kriyabreathing.app.data

import java.time.LocalDate

/** One diary/day-log input for reflection (mirrors Prefs.DiaryEntry + DayStat). */
data class ReflectionEntry(
    val date: LocalDate,
    val note: String,
    val practiceName: String = "",
    val minutes: Int = 0
)

/** A weekly introspection summary composed from the practitioner's own words. */
data class WeeklyIntrospection(
    val sittings: Int,
    val totalMinutes: Int,
    val themes: List<String>,
    val summary: String,
    val mirrorQuestion: String,
    val suggestedLessonId: String?
)

/**
 * The Reflection Companion (v0.2.0): local-first mirror questions
 * and weekly introspection, composed deterministically from the
 * practitioner's own diary notes and the lesson just studied.
 *
 * Guardrails (panel verdict, absolute):
 *  - It speaks as "your reflection companion" — never as Babaji,
 *    never in a guru's first-person voice, never offering blessings
 *    or messages from the Master.
 *  - It only mirrors the practitioner's own words and the lesson's
 *    themes; it invents no teaching.
 *  - Everything is computed on-device from local inputs; diary text
 *    never leaves the phone.
 */
object ReflectionCompanion {

    private val STOPWORDS = setOf(
        "the", "a", "an", "and", "or", "of", "to", "in", "is", "was", "were", "i", "my",
        "me", "it", "its", "for", "with", "on", "at", "by", "from", "this", "that",
        "felt", "feel", "feels", "today", "really", "very", "just", "like", "when",
        "then", "than", "but", "so", "after", "before", "during", "again", "still"
    )

    /** Gentle mirror templates; {word} is the practitioner's own keyword. */
    private val TEMPLATES = listOf(
        "You wrote of \"{word}\" — where in the body did you feel it most?",
        "Your note returns to \"{word}\". What was happening just before it arose?",
        "\"{word}\" appears in your words. What changed, even slightly, as the sitting went on?",
        "You named \"{word}\". If it could speak for a moment, what might it ask of you?",
        "Sitting with \"{word}\" — what would it mean to meet it again tomorrow, without pushing it away?"
    )

    private val FALLBACK_QUESTIONS = listOf(
        "What did this sitting leave with you — in the body first, then in the mind?",
        "Where did attention rest most easily today, and where did it refuse to stay?",
        "What is one honest sentence about today's practice that you have not yet written?"
    )

    /** Keywords of a note, most frequent first (deterministic order). */
    fun keywords(note: String, limit: Int = 5): List<String> =
        note.lowercase().split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 && it !in STOPWORDS }
            .groupingBy { it }.eachCount()
            .entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(limit).map { it.key }

    /**
     * One gentle mirror question for the Reflect note just written,
     * drawn from the note's own keywords and the lesson studied.
     * Deterministic for the same inputs.
     */
    fun mirrorQuestion(lesson: Lesson?, note: String): String {
        val words = keywords(note)
        if (words.isEmpty()) {
            val seed = (lesson?.id ?: "none").hashCode()
            return FALLBACK_QUESTIONS[Math.floorMod(seed, FALLBACK_QUESTIONS.size)]
        }
        val seed = (note.hashCode() * 31 + (lesson?.id?.hashCode() ?: 0))
        val template = TEMPLATES[Math.floorMod(seed, TEMPLATES.size)]
        val question = template.replace("{word}", words.first())
        val theme = lesson?.let { lessonTheme(it) }
        return if (theme != null) {
            "$question Today's lesson spoke of $theme — did any of that touch what you wrote?"
        } else question
    }

    /** Short theme phrase per lesson for mirror questions (null = none). */
    fun lessonTheme(lesson: Lesson): String? = when (lesson.id) {
        "foundations-1-what-kriya-is" -> "action performed with awareness"
        "foundations-2-spine-and-breath" -> "the breath as the handle on the mind"
        "foundations-3-sitting-well" -> "sitting well and the no-hold kindness"
        "foundations-4-watching-the-breath" -> "watching the breath without controlling it"
        "foundations-5-the-lineage" -> "the lineage that carried this teaching"
        "foundations-6-householder" -> "practice inside a working life"
        "foundations-7-given-by-a-teacher" -> "what is given by a teacher"
        "core-1-eight-stroke-mastery" -> "evenness of effort, stroke by stroke"
        "core-2-segmented-ratios" -> "choosing the ratio the moment needs"
        "core-3-breath-of-fire-safely" -> "knowing when today is a day for fire, and when for gentleness"
        "core-4-sat-kriya-foundations" -> "rest as part of the practice"
        "core-5-one-minute-breath-levels" -> "softness inside effort"
        "core-6-cooling-breaths" -> "cooling what has heated"
        "core-7-mantra-breaths" -> "sound refined into silence"
        "spine-1-antar-naad" -> "the hands travelling the spine's geography"
        "spine-2-five-winds" -> "prana and apana, the two currents"
        "spine-3-central-channel" -> "the central channel and the map of the spine"
        "spine-4-chakras-map" -> "the centres as a map, not a machine"
        "spine-5-awareness-kriyas" -> "receiving each experience once, without grasping"
        "spine-6-gaze-and-stillness" -> "steadiness of the gaze"
        "spine-7-silence-and-paravastha" -> "silence inhabited rather than produced"
        "lineage-1-patanjali" -> "discipline, study and surrender"
        "lineage-2-lahiri" -> "faithfulness inside a working life"
        "lineage-3-yukteswar" -> "reverence and rigour in one hand"
        "lineage-4-yogananda" -> "structure that carries practice across distance"
        "lineage-5-schools" -> "many families, one word"
        "lineage-6-karma" -> "the seed noticed before it is planted"
        "lineage-7-closed-door" -> "reverence at the closed door"
        else -> null
    }

    /**
     * Weekly introspection from diary entries and the day log:
     * themes from the practitioner's own keywords, a plain summary of
     * sittings and minutes, one mirror question, and the next Learn
     * lesson as a suggestion. Pure and deterministic.
     */
    fun weeklyIntrospection(
        entries: List<ReflectionEntry>,
        recentDays: List<DayStat>,
        completedLessonIds: Set<String>,
        today: LocalDate = LocalDate.now()
    ): WeeklyIntrospection {
        val weekEntries = entries.filter {
            !it.date.isBefore(today.minusDays(6)) && !it.date.isAfter(today)
        }
        val sittings = recentDays.filter {
            !it.date.isBefore(today.minusDays(6)) && !it.date.isAfter(today)
        }.sumOf { it.sittings }
        val totalMinutes = recentDays.filter {
            !it.date.isBefore(today.minusDays(6)) && !it.date.isAfter(today)
        }.sumOf { it.minutes }
        val themes = keywords(weekEntries.joinToString(" ") { it.note }, limit = 3)
        val average = AdaptivePlan.sevenDayAverageMinutes(recentDays, today)
        val summary = buildString {
            append("Your reflection companion, looking back over your week: ")
            append("you sat $sittings time${if (sittings == 1) "" else "s"} ")
            append("for $totalMinutes minutes in all — a 7-day average of ")
            append("${"%.1f".format(average)} minutes a day. ")
            if (themes.isNotEmpty()) {
                append("Your own words returned to ${themes.joinToString(", ")}. ")
            }
            append(
                when {
                    sittings >= 5 -> "A steady week. Notice what steadiness made possible."
                    sittings in 1..4 -> "A week with sittings in it. Each one counts; the average carries the story."
                    else -> "A quiet week for practice. Weather, not failure — begin again gently."
                }
            )
        }
        val question = if (themes.isNotEmpty()) {
            "Your notes kept returning to \"${themes.first()}\". Sitting with the whole week at once — what is that word asking of you now?"
        } else {
            "What is one honest sentence about this week that you have not yet written?"
        }
        return WeeklyIntrospection(
            sittings = sittings,
            totalMinutes = totalMinutes,
            themes = themes,
            summary = summary,
            mirrorQuestion = question,
            suggestedLessonId = LearnContent.nextLesson(completedLessonIds)?.id
        )
    }
}
