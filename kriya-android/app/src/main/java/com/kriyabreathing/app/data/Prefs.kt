package com.kriyabreathing.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

private val Context.dataStore by preferencesDataStore(name = "kriya_prefs")

/** One day of practice, for the gentle 7-day view. */
data class DayStat(val date: LocalDate, val sittings: Int, val minutes: Int)

/** A private diary reflection, stored only on this device. */
data class DiaryEntry(
    val atMillis: Long,
    val practiceName: String,
    val seconds: Int,
    val note: String
)

/** A user-saved sadhana routine: an ordered chain of existing sessions. */
data class SavedRoutine(val name: String, val segments: List<RoutineSegment>)

data class RoutineSegment(val techniqueId: String, val minutes: Int)

/**
 * On-device practice data: caution acknowledgements (shown once per gated
 * technique), voice/sound preferences, practice totals, the per-day log
 * behind the 7-day view, the spiritual diary, saved routines, presence
 * reminder choices and Learn progress. Nothing leaves the device.
 */
class Prefs(private val context: Context) {

    private fun cautionKey(techniqueId: String) =
        booleanPreferencesKey("caution_done_$techniqueId")

    fun cautionDone(techniqueId: String): Flow<Boolean> =
        context.dataStore.data.map { it[cautionKey(techniqueId)] ?: false }

    suspend fun setCautionDone(techniqueId: String) {
        context.dataStore.edit { it[cautionKey(techniqueId)] = true }
    }

    val voiceOn: Flow<Boolean> =
        context.dataStore.data.map { it[VOICE_ON] ?: true }

    val soundOn: Flow<Boolean> =
        context.dataStore.data.map { it[SOUND_ON] ?: true }

    suspend fun setVoiceOn(on: Boolean) {
        context.dataStore.edit { it[VOICE_ON] = on }
    }

    suspend fun setSoundOn(on: Boolean) {
        context.dataStore.edit { it[SOUND_ON] = on }
    }

    val totalSessions: Flow<Int> =
        context.dataStore.data.map { it[TOTAL_SESSIONS] ?: 0 }

    val totalMinutes: Flow<Int> =
        context.dataStore.data.map { it[TOTAL_MINUTES] ?: 0 }

    suspend fun recordSession(seconds: Int) {
        val today = LocalDate.now().toString()
        context.dataStore.edit { prefs ->
            prefs[TOTAL_SESSIONS] = (prefs[TOTAL_SESSIONS] ?: 0) + 1
            prefs[TOTAL_MINUTES] = (prefs[TOTAL_MINUTES] ?: 0) + (seconds / 60)
            // Per-day log: "yyyy-MM-dd:sittings:minutes;..." capped at 120 days.
            val days = parseDayLog(prefs[DAY_LOG] ?: "").toMutableMap()
            val prev = days[today]
            days[today] = DayStat(
                LocalDate.parse(today),
                (prev?.sittings ?: 0) + 1,
                (prev?.minutes ?: 0) + (seconds / 60)
            )
            val cutoff = LocalDate.now().minusDays(120)
            prefs[DAY_LOG] = days.values
                .filter { !it.date.isBefore(cutoff) }
                .sortedBy { it.date }
                .joinToString(";") { "${it.date}:${it.sittings}:${it.minutes}" }
        }
    }

    /** Last 14 days of practice (oldest first), zero-filled. */
    val last14Days: Flow<List<DayStat>> =
        context.dataStore.data.map { prefs ->
            val days = parseDayLog(prefs[DAY_LOG] ?: "")
            val today = LocalDate.now()
            (13 downTo 0).map { back ->
                val d = today.minusDays(back.toLong())
                days[d.toString()] ?: DayStat(d, 0, 0)
            }
        }

    private fun parseDayLog(raw: String): Map<String, DayStat> {
        if (raw.isBlank()) return emptyMap()
        return raw.split(";").mapNotNull { part ->
            val bits = part.split(":")
            if (bits.size != 3) return@mapNotNull null
            runCatching {
                DayStat(LocalDate.parse(bits[0]), bits[1].toInt(), bits[2].toInt())
            }.getOrNull()
        }.associateBy { it.date.toString() }
    }

    // ------------------------------------------------------------ Silence
    val silenceMinutes: Flow<Int> =
        context.dataStore.data.map { it[SILENCE_MINUTES] ?: 10 }

    suspend fun setSilenceMinutes(minutes: Int) {
        context.dataStore.edit { it[SILENCE_MINUTES] = minutes }
    }

    // -------------------------------------------------------------- Diary
    val diary: Flow<List<DiaryEntry>> =
        context.dataStore.data.map { prefs -> parseDiary(prefs[DIARY] ?: "") }

    suspend fun addDiaryEntry(entry: DiaryEntry) {
        context.dataStore.edit { prefs ->
            val entries = parseDiary(prefs[DIARY] ?: "").toMutableList()
            entries.add(0, entry)
            prefs[DIARY] = diaryToJson(entries.take(200))
        }
    }

    suspend fun deleteDiaryEntry(atMillis: Long) {
        context.dataStore.edit { prefs ->
            val entries = parseDiary(prefs[DIARY] ?: "")
                .filterNot { it.atMillis == atMillis }
            prefs[DIARY] = diaryToJson(entries)
        }
    }

    private fun parseDiary(raw: String): List<DiaryEntry> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                DiaryEntry(
                    atMillis = o.optLong("at"),
                    practiceName = o.optString("name"),
                    seconds = o.optInt("seconds"),
                    note = o.optString("note")
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun diaryToJson(entries: List<DiaryEntry>): String {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject()
                    .put("at", e.atMillis)
                    .put("name", e.practiceName)
                    .put("seconds", e.seconds)
                    .put("note", e.note)
            )
        }
        return arr.toString()
    }

    // ----------------------------------------------------------- Routines
    val routines: Flow<List<SavedRoutine>> =
        context.dataStore.data.map { prefs -> parseRoutines(prefs[ROUTINES] ?: "") }

    suspend fun saveRoutine(routine: SavedRoutine) {
        context.dataStore.edit { prefs ->
            val all = parseRoutines(prefs[ROUTINES] ?: "")
                .filterNot { it.name == routine.name } + routine
            prefs[ROUTINES] = routinesToJson(all)
        }
    }

    suspend fun deleteRoutine(name: String) {
        context.dataStore.edit { prefs ->
            prefs[ROUTINES] = routinesToJson(
                parseRoutines(prefs[ROUTINES] ?: "").filterNot { it.name == name }
            )
        }
    }

    private fun parseRoutines(raw: String): List<SavedRoutine> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                val segs = o.optJSONArray("segments") ?: JSONArray()
                SavedRoutine(
                    name = o.optString("name"),
                    segments = (0 until segs.length()).map { j ->
                        val s = segs.getJSONObject(j)
                        RoutineSegment(s.optString("tech"), s.optInt("minutes", 3))
                    }
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun routinesToJson(routines: List<SavedRoutine>): String {
        val arr = JSONArray()
        routines.forEach { r ->
            val segs = JSONArray()
            r.segments.forEach { s ->
                segs.put(JSONObject().put("tech", s.techniqueId).put("minutes", s.minutes))
            }
            arr.put(JSONObject().put("name", r.name).put("segments", segs))
        }
        return arr.toString()
    }

    // --------------------------------------------------- Presence reminders
    val presenceOn: Flow<Boolean> =
        context.dataStore.data.map { it[PRESENCE_ON] ?: false }

    /** Chosen reminder times as "HH:mm" strings, at most three. */
    val presenceTimes: Flow<List<String>> =
        context.dataStore.data.map { prefs ->
            (prefs[PRESENCE_TIMES] ?: "07:00,19:00")
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }
        }

    suspend fun setPresence(on: Boolean, times: List<String>) {
        context.dataStore.edit {
            it[PRESENCE_ON] = on
            it[PRESENCE_TIMES] = times.take(3).joinToString(",")
        }
    }

    // -------------------------------------------------------- Sit Together
    val sitTogetherReminder: Flow<Boolean> =
        context.dataStore.data.map { it[SIT_TOGETHER_REMINDER] ?: false }

    suspend fun setSitTogetherReminder(on: Boolean) {
        context.dataStore.edit { it[SIT_TOGETHER_REMINDER] = on }
    }

    // -------------------------------------------------------------- Learn
    val completedLessons: Flow<Set<String>> =
        context.dataStore.data.map { it[COMPLETED_LESSONS] ?: emptySet() }

    suspend fun setLessonComplete(lessonId: String, complete: Boolean) {
        context.dataStore.edit { prefs ->
            val current = (prefs[COMPLETED_LESSONS] ?: emptySet()).toMutableSet()
            if (complete) current.add(lessonId) else current.remove(lessonId)
            prefs[COMPLETED_LESSONS] = current
        }
    }

    private companion object {
        val VOICE_ON = booleanPreferencesKey("voice_on")
        val SOUND_ON = booleanPreferencesKey("sound_on")
        val TOTAL_SESSIONS = intPreferencesKey("total_sessions")
        val TOTAL_MINUTES = intPreferencesKey("total_minutes")
        val DAY_LOG = stringPreferencesKey("day_log")
        val SILENCE_MINUTES = intPreferencesKey("silence_minutes")
        val DIARY = stringPreferencesKey("diary")
        val ROUTINES = stringPreferencesKey("routines")
        val PRESENCE_ON = booleanPreferencesKey("presence_on")
        val PRESENCE_TIMES = stringPreferencesKey("presence_times")
        val COMPLETED_LESSONS = stringSetPreferencesKey("completed_lessons")
        val SIT_TOGETHER_REMINDER = booleanPreferencesKey("sit_together_reminder")
    }
}
