package com.kriyabreathing.app.data

import com.kriyabreathing.app.session.Programs
import java.time.DayOfWeek
import java.time.LocalDate

/** What the practitioner is practising for (onboarding). */
enum class SadhanaGoal { CALM, ENERGY, DEVOTION, SLEEP, FOCUS }

/** Self-described experience (onboarding). */
enum class ExperienceLevel { BEGINNER, ESTABLISHED, ADVANCED }

/** One planned day of a weekly sadhana plan. */
data class PlannedDay(
    val date: LocalDate,
    val techniqueId: String,
    val minutes: Int,
    val fadeLevel: Programs.FadeLevel,
    val lessonId: String?,
    val note: String,
    /** Calendar observance name when the day carries one (Sacred Calendar). */
    val observance: String? = null
)

/** A generated week of practice. Pure data; UI renders it. */
data class WeeklyPlan(
    val weekStart: LocalDate,
    val days: List<PlannedDay>,
    val adherence: Double,
    val trendNote: String
)

/**
 * The Adaptive Sadhana Plan (v0.2.0): deterministic rules over the
 * practitioner's own local practice data — no cloud, no model.
 *
 * Inputs: goal, minutes available, experience, and the recent day
 * log ([DayStat] from Prefs). Outputs a 7-day plan of techniques,
 * lengths, guided-to-silent fade levels and the next Learn lesson.
 *
 * Rules (panel-verdict spirit — forgiving, never scolding):
 *  - Steady weeks (adherence ≥ 0.7) lengthen gradually (+10%, capped
 *    by availability + 10) and deepen the fade one step.
 *  - Missed days soften: 3+ missed days in the last week shortens
 *    sits to ~70% and steps the fade back — a gentle restart, never
 *    a broken-chain warning.
 *  - Sunday carries silence + weekly introspection.
 *  - Sacred Calendar observances override the day's technique
 *    (full moon → Antar Naad, Ekadashi → Hong-Sau, guru days →
 *    silence/lineage).
 * All functions are pure and unit-testable.
 */
object AdaptivePlan {

    /** Technique pools per goal, in rotation order (all guided ids). */
    private val pools: Map<SadhanaGoal, List<String>> = mapOf(
        SadhanaGoal.CALM to listOf("hong_sau", "segmented", "sitali", "come_back", "chakra_anusandhana"),
        SadhanaGoal.ENERGY to listOf("eight_stroke", "breath_of_fire", "sat_kriya", "ego_eradicator", "segmented"),
        SadhanaGoal.DEVOTION to listOf("antar_naad", "kirtan_kriya", "om_japa_chakras", "prana_ahuti", "hong_sau"),
        SadhanaGoal.SLEEP to listOf("sitali", "segmented", "come_back", "swaroopa_darshan", "sitkari"),
        SadhanaGoal.FOCUS to listOf("eight_stroke", "one_minute", "shambhavi", "chakra_anusandhana", "hong_sau")
    )

    /** Base fade by experience before adherence adjustment. */
    fun baseFade(experience: ExperienceLevel): Programs.FadeLevel = when (experience) {
        ExperienceLevel.BEGINNER -> Programs.FadeLevel.FULL_GUIDED
        ExperienceLevel.ESTABLISHED -> Programs.FadeLevel.GUIDED_START_END
        ExperienceLevel.ADVANCED -> Programs.FadeLevel.MINIMAL_CUES
    }

    private fun fadeStep(level: Programs.FadeLevel, delta: Int): Programs.FadeLevel {
        val all = Programs.FadeLevel.entries
        return all[(level.ordinal + delta).coerceIn(0, all.size - 1)]
    }

    /**
     * Adherence over the last 7 days ending yesterday: days with at
     * least one sitting / 7. Days absent from [recentDays] count as
     * missed.
     */
    fun adherence(recentDays: List<DayStat>, today: LocalDate): Double {
        val byDate = recentDays.associateBy { it.date }
        var sat = 0
        for (i in 1..7) {
            val d = today.minusDays(i.toLong())
            if ((byDate[d]?.sittings ?: 0) > 0) sat++
        }
        return sat / 7.0
    }

    /** Planned minutes for a day, after lengthening/softening rules. */
    fun plannedMinutes(minutesAvailable: Int, adherence: Double): Int {
        val base = minutesAvailable.coerceIn(3, 45)
        return when {
            adherence >= 0.7 -> minOf(base + 10, (base * 1.1).toInt().coerceAtLeast(base + 1))
            adherence <= 0.4 -> maxOf(3, (base * 0.7).toInt())
            else -> base
        }
    }

    /** Fade level after adherence adjustment (steady deepens, missed softens). */
    fun plannedFade(experience: ExperienceLevel, adherence: Double): Programs.FadeLevel = when {
        adherence >= 0.7 -> fadeStep(baseFade(experience), +1)
        adherence <= 0.4 -> fadeStep(baseFade(experience), -1)
        else -> baseFade(experience)
    }

    /**
     * Generates the 7-day plan starting at [weekStart] (any day;
     * days are consecutive). [completedLessonIds] drives the Learn
     * progression: the next incomplete lesson is attached to the
     * first three days of the week.
     */
    fun weeklyPlan(
        goal: SadhanaGoal,
        minutesAvailable: Int,
        experience: ExperienceLevel,
        recentDays: List<DayStat>,
        completedLessonIds: Set<String>,
        weekStart: LocalDate = LocalDate.now()
    ): WeeklyPlan {
        val adh = adherence(recentDays, weekStart)
        val minutes = plannedMinutes(minutesAvailable, adh)
        val fade = plannedFade(experience, adh)
        val pool = pools.getValue(goal)
        val nextLesson = LearnContent.nextLesson(completedLessonIds)
        val events = SacredCalendar.eventsBetween(weekStart, weekStart.plusDays(6))
            .associateBy { it.date }

        val days = (0..6).map { offset ->
            val date = weekStart.plusDays(offset.toLong())
            val event = events[date]
            val isSunday = date.dayOfWeek == DayOfWeek.SUNDAY
            val techniqueId = when {
                event?.techniqueId != null -> event.techniqueId
                isSunday -> "silence"
                else -> pool[offset % pool.size]
            }
            val dayMinutes = when {
                isSunday -> maxOf(10, minutes)
                techniqueId == "sitali" || techniqueId == "sitkari" -> 3
                else -> minutes
            }
            val lessonId = when {
                event?.lessonId != null -> event.lessonId
                offset < 3 -> nextLesson?.id
                else -> null
            }
            val note = when {
                event != null -> "${event.name} — ${event.note.substringBefore(". ")}."
                isSunday -> "Sunday: silence and weekly introspection. Read your diary notes from the week."
                adh <= 0.4 && offset == 0 -> "A gentle restart — shorter sits, fuller guidance. Begin again without rehearsing disappointment."
                adh >= 0.7 && offset == 0 -> "A steady week behind you — sits lengthen a little, guidance quiets a little."
                else -> "Today's sadhana, sized to your week."
            }
            PlannedDay(
                date = date,
                techniqueId = techniqueId,
                minutes = dayMinutes,
                fadeLevel = if (isSunday) Programs.FadeLevel.SILENT_WITH_BELLS else fade,
                lessonId = lessonId,
                note = note,
                observance = event?.name
            )
        }
        val trendNote = when {
            adh >= 0.7 -> "Rising — your 7-day average is strong. The plan lengthens gently."
            adh <= 0.4 -> "Restart gently — a missed stretch is weather, not failure. The plan softens."
            else -> "Steady — the plan holds your current rhythm."
        }
        return WeeklyPlan(weekStart, days, adh, trendNote)
    }

    /** Today's planned sit from a weekly plan (null outside the plan week). */
    fun today(plan: WeeklyPlan, date: LocalDate = LocalDate.now()): PlannedDay? =
        plan.days.firstOrNull { it.date == date }

    /**
     * 7-day rolling average of practice minutes (the panel's forgiving
     * steadiness metric), ending at [today].
     */
    fun sevenDayAverageMinutes(recentDays: List<DayStat>, today: LocalDate): Double {
        val byDate = recentDays.associateBy { it.date }
        var total = 0
        for (i in 0..6) total += byDate[today.minusDays(i.toLong())]?.minutes ?: 0
        return total / 7.0
    }
}
