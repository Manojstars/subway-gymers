package com.kriyabreathing.app.data

/**
 * Saved Sadhana routines (panel selection): curated Morning/Evening
 * sequences of existing sessions + silence, one tap, transition bowls.
 * The teacher's order is preserved — the practitioner may lengthen a
 * segment, never reshuffle the curated arc. User routines are composed
 * only of existing sessions and silence.
 */
object Routines {

    val morning = SavedRoutine(
        name = "Morning Sadhana",
        segments = listOf(
            RoutineSegment("eight_stroke", 3),
            RoutineSegment("hong_sau", 10),
            RoutineSegment("silence", 10)
        )
    )

    val evening = SavedRoutine(
        name = "Evening Sadhana",
        segments = listOf(
            RoutineSegment("segmented", 5),
            RoutineSegment("sitali", 3),
            RoutineSegment("silence", 15)
        )
    )

    val curated: List<SavedRoutine> = listOf(morning, evening)

    fun describe(routine: SavedRoutine): String =
        routine.segments.joinToString("  →  ") { seg ->
            val name = runCatching { Techniques.byIdOrSilence(seg.techniqueId).name }
                .getOrDefault(seg.techniqueId)
            "$name ${seg.minutes} min"
        }

    fun totalMinutes(routine: SavedRoutine): Int =
        routine.segments.sumOf { it.minutes }
}
