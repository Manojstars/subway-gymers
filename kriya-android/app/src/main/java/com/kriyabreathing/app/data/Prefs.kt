package com.kriyabreathing.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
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

/** Cached premium entitlement (billing slice writes, UI reads). */
data class EntitlementCache(
    val tier: String = TIER_FREE,
    val expiryAtMillis: Long = 0L,
    val source: String = ""
) {
    /** True when premium is active at [nowMillis]; expiry 0 = lifetime. */
    fun isActive(nowMillis: Long): Boolean =
        tier != TIER_FREE && (expiryAtMillis == 0L || expiryAtMillis > nowMillis)

    companion object {
        const val TIER_FREE = "free"
        const val TIER_PREMIUM = "premium"
        const val TIER_LIFETIME = "lifetime"
    }
}

/**
 * On-device practice data: caution acknowledgements (shown once per gated
 * technique), voice/sound preferences, practice totals, the per-day log
 * behind the 7-day view, the spiritual diary, saved routines, presence
 * reminder choices and Learn progress. Nothing leaves the device.
 *
 * v0.2.0: the diary moved to an encrypted, backup-excluded store
 * ([DiaryStore]); the public diary API is unchanged. New preference
 * groups (onboarding, audio mix, accessibility, funnel, sankalpa,
 * entitlement cache, retention copy) serve the UI/growth/billing
 * slices — see PLATFORM-API-V020.md.
 */
class Prefs(private val context: Context) {

    private val diaryStore: DiaryStore get() = AndroidDiaryStore.get(context)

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
        val today = LocalDate.now()
        val nowMillis = System.currentTimeMillis()
        context.dataStore.edit { prefs ->
            prefs[TOTAL_SESSIONS] = (prefs[TOTAL_SESSIONS] ?: 0) + 1
            prefs[TOTAL_MINUTES] = (prefs[TOTAL_MINUTES] ?: 0) + (seconds / 60)
            prefs[DAY_LOG] = DayLogMath.record(prefs[DAY_LOG] ?: "", today, seconds)
            if ((prefs[FIRST_SIT_AT] ?: 0L) == 0L) prefs[FIRST_SIT_AT] = nowMillis
            prefs[LAST_SIT_AT] = nowMillis
            prefs[LAST_SIT_DATE] = today.toString()
        }
    }

    /** Last 14 days of practice (oldest first), zero-filled. */
    val last14Days: Flow<List<DayStat>> =
        context.dataStore.data.map { prefs ->
            DayLogMath.lastDays(prefs[DAY_LOG] ?: "", LocalDate.now(), 14)
        }

    // ------------------------------------------------------------ Silence
    val silenceMinutes: Flow<Int> =
        context.dataStore.data.map { it[SILENCE_MINUTES] ?: 10 }

    suspend fun setSilenceMinutes(minutes: Int) {
        context.dataStore.edit { it[SILENCE_MINUTES] = minutes }
    }

    // -------------------------------------------------------------- Diary
    // Encrypted store (v0.2.0). Same public API as v0.1.0; the legacy
    // plaintext DataStore value is migrated once, then erased.
    val diary: Flow<List<DiaryEntry>> = flow {
        migrateDiaryIfNeeded()
        emitAll(diaryStore.entries)
    }.flowOn(Dispatchers.IO)

    /** Safe to call repeatedly; only the first call does work. */
    suspend fun migrateDiaryIfNeeded() {
        val legacy = context.dataStore.data.first()[DIARY]
        if (legacy.isNullOrBlank()) {
            withContext(Dispatchers.IO) { diaryStore.load() }
            return
        }
        val consumed = withContext(Dispatchers.IO) { diaryStore.migrateLegacy(legacy) }
        if (consumed) {
            context.dataStore.edit { it.remove(DIARY) }
        }
    }

    suspend fun addDiaryEntry(entry: DiaryEntry) {
        migrateDiaryIfNeeded()
        withContext(Dispatchers.IO) { diaryStore.add(entry) }
    }

    suspend fun deleteDiaryEntry(atMillis: Long) {
        migrateDiaryIfNeeded()
        withContext(Dispatchers.IO) { diaryStore.delete(atMillis) }
    }

    /** Erases the whole diary (encrypted store + any legacy value). */
    suspend fun deleteAllDiary() {
        withContext(Dispatchers.IO) { diaryStore.deleteAll() }
        context.dataStore.edit { it.remove(DIARY) }
    }

    /**
     * "Delete all my data" (Settings): diary, practice history,
     * routines, Learn progress and every preference on this device.
     * Premium is unaffected — it belongs to the Google Play account
     * and returns via Restore Purchases.
     */
    suspend fun clearAllData() {
        withContext(Dispatchers.IO) { diaryStore.deleteAll() }
        context.dataStore.edit { it.clear() }
        // UI preferences and the reminder mirror are user data too.
        // The entitlement cache is deliberately kept: it is a derived
        // record of the Play purchase, and Settings copy promises
        // Premium is unaffected by delete-all.
        context.getSharedPreferences("kriya_ui_v020", Context.MODE_PRIVATE)
            .edit().clear().apply()
        context.getSharedPreferences("presence_mirror", Context.MODE_PRIVATE)
            .edit().clear().apply()
    }

    // ------------------------------------------------------ Voice source
    /**
     * Guide-voice source: "recorded" (bundled Calming Shawl clips) or
     * "device" (on-device text-to-speech). The device option is the
     * licence-safe fallback and a user choice in Settings.
     */
    val voiceSource: Flow<String> =
        context.dataStore.data.map { it[VOICE_SOURCE] ?: VOICE_RECORDED }

    suspend fun setVoiceSource(source: String) {
        context.dataStore.edit {
            it[VOICE_SOURCE] = if (source == VOICE_DEVICE) VOICE_DEVICE else VOICE_RECORDED
        }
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

    // ============================================================ v0.2.0

    // ------------------------------------------------------ Profile (v0.5.0)
    /**
     * Practitioner profile (name, age band, intention, Google sub),
     * stored as TokenVault ciphertext (AES-256-GCM, Keystore key) —
     * the same protection as the diary and the entitlement token.
     * Undecryptable/absent reads as null; the welcome flow then runs.
     */
    val profile: Flow<UserProfile?> =
        context.dataStore.data.map { prefs ->
            val stored = prefs[PROFILE_V050] ?: return@map null
            val plain = com.kriyabreathing.app.billing.TokenVault.decrypt(stored)
                ?: return@map null
            ProfileCodec.decode(plain)
        }

    suspend fun saveProfile(profile: UserProfile) {
        val cipher = com.kriyabreathing.app.billing.TokenVault
            .encrypt(ProfileCodec.encode(profile))
        context.dataStore.edit { prefs ->
            if (cipher != null) prefs[PROFILE_V050] = cipher
            // The v0.5.0 welcome supersedes the v0.2.0 onboarding flag.
            prefs[ONBOARDING_COMPLETE] = profile.welcomeComplete
        }
    }

    /** Erases the profile (account deletion). Practice data is kept
     *  unless delete-all-data is chosen. */
    suspend fun clearProfile() {
        context.dataStore.edit { it.remove(PROFILE_V050) }
    }

    // --------------------------------------------------------- Onboarding
    val onboardingComplete: Flow<Boolean> =
        context.dataStore.data.map { it[ONBOARDING_COMPLETE] ?: false }

    suspend fun setOnboardingComplete(done: Boolean) {
        context.dataStore.edit { it[ONBOARDING_COMPLETE] = done }
    }

    /** Practitioner's stated goal (free-form id from the UI slice). */
    val goal: Flow<String> =
        context.dataStore.data.map { it[GOAL] ?: "" }

    suspend fun setGoal(goal: String) {
        context.dataStore.edit { it[GOAL] = goal }
    }

    /** Preferred daily sit time, "HH:mm". */
    val preferredSitTime: Flow<String> =
        context.dataStore.data.map { it[PREFERRED_SIT_TIME] ?: "06:30" }

    suspend fun setPreferredSitTime(hhmm: String) {
        context.dataStore.edit { it[PREFERRED_SIT_TIME] = hhmm }
    }

    /** UI/voice language: "en" or "hi". */
    val language: Flow<String> =
        context.dataStore.data.map { it[LANGUAGE] ?: "en" }

    suspend fun setLanguage(code: String) {
        context.dataStore.edit { it[LANGUAGE] = if (code == "hi") "hi" else "en" }
    }

    // ---------------------------------------------------------- Audio mix
    /** Guide-voice volume 0f..1f. */
    val voiceVolume: Flow<Float> =
        context.dataStore.data.map { (it[VOICE_VOLUME] ?: 1f).coerceIn(0f, 1f) }

    suspend fun setVoiceVolume(volume: Float) {
        context.dataStore.edit { it[VOICE_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    /** Ambience volume 0f..1f. */
    val ambienceVolume: Flow<Float> =
        context.dataStore.data.map { (it[AMBIENCE_VOLUME] ?: 0.5f).coerceIn(0f, 1f) }

    suspend fun setAmbienceVolume(volume: Float) {
        context.dataStore.edit { it[AMBIENCE_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    val ambienceEnabled: Flow<Boolean> =
        context.dataStore.data.map { it[AMBIENCE_ENABLED] ?: false }

    suspend fun setAmbienceEnabled(on: Boolean) {
        context.dataStore.edit { it[AMBIENCE_ENABLED] = on }
    }

    /** Ambience kind id: "none", "rain", "temple_bells", "tanpura", ... */
    val ambienceType: Flow<String> =
        context.dataStore.data.map { it[AMBIENCE_TYPE] ?: "none" }

    suspend fun setAmbienceType(type: String) {
        context.dataStore.edit { it[AMBIENCE_TYPE] = type }
    }

    // ------------------------------------------------------- Accessibility
    val hapticsEnabled: Flow<Boolean> =
        context.dataStore.data.map { it[HAPTICS_ENABLED] ?: true }

    suspend fun setHapticsEnabled(on: Boolean) {
        context.dataStore.edit { it[HAPTICS_ENABLED] = on }
    }

    /**
     * Reduced-motion override: null = follow system, true = reduce,
     * false = full motion. Stored as "system"/"on"/"off".
     */
    val reducedMotionOverride: Flow<Boolean?> =
        context.dataStore.data.map {
            when (it[REDUCED_MOTION]) {
                "on" -> true
                "off" -> false
                else -> null
            }
        }

    suspend fun setReducedMotionOverride(value: Boolean?) {
        context.dataStore.edit {
            it[REDUCED_MOTION] = when (value) {
                true -> "on"
                false -> "off"
                null -> "system"
            }
        }
    }

    // -------------------------------------------------------------- Funnel
    val firstSitAt: Flow<Long> =
        context.dataStore.data.map { it[FIRST_SIT_AT] ?: 0L }

    val lastSitAt: Flow<Long> =
        context.dataStore.data.map { it[LAST_SIT_AT] ?: 0L }

    val lastSitDate: Flow<LocalDate?> =
        context.dataStore.data.map { prefs ->
            prefs[LAST_SIT_DATE]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        }

    /** Completion-chain taps (tomorrow-arm / share blessing chain). */
    val chainTaps: Flow<Int> =
        context.dataStore.data.map { it[CHAIN_TAPS] ?: 0 }

    suspend fun incrementChainTaps() {
        context.dataStore.edit { it[CHAIN_TAPS] = (it[CHAIN_TAPS] ?: 0) + 1 }
    }

    /** Computed retention funnel (D1/D7 from the day log). */
    val funnel: Flow<FunnelStats> =
        context.dataStore.data.map { prefs ->
            FunnelMath.compute(
                dayLogRaw = prefs[DAY_LOG] ?: "",
                firstSitAtMillis = prefs[FIRST_SIT_AT] ?: 0L,
                sessionCount = prefs[TOTAL_SESSIONS] ?: 0,
                chainTaps = prefs[CHAIN_TAPS] ?: 0,
                lastSitDate = prefs[LAST_SIT_DATE]
                    ?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                today = LocalDate.now()
            )
        }

    // ------------------------------------------------------------ Sankalpa
    // 40-Day Sankalpa Offering: offerings are counted, never broken.
    val sankalpaStartAt: Flow<Long> =
        context.dataStore.data.map { it[SANKALPA_START_AT] ?: 0L }

    val sankalpaOfferings: Flow<Int> =
        context.dataStore.data.map { it[SANKALPA_OFFERINGS] ?: 0 }

    suspend fun startSankalpa() {
        context.dataStore.edit {
            it[SANKALPA_START_AT] = System.currentTimeMillis()
            it[SANKALPA_OFFERINGS] = 0
            it.remove(SANKALPA_LAST_OFFERING_DATE)
        }
    }

    /** Records today's offering once per calendar day. Returns count. */
    suspend fun addSankalpaOffering(): Int {
        var count = 0
        val today = LocalDate.now().toString()
        context.dataStore.edit { prefs ->
            count = prefs[SANKALPA_OFFERINGS] ?: 0
            if (prefs[SANKALPA_LAST_OFFERING_DATE] != today) {
                count += 1
                prefs[SANKALPA_OFFERINGS] = count
                prefs[SANKALPA_LAST_OFFERING_DATE] = today
                if ((prefs[SANKALPA_START_AT] ?: 0L) == 0L) {
                    prefs[SANKALPA_START_AT] = System.currentTimeMillis()
                }
            }
        }
        return count
    }

    // ----------------------------------------------------------- Retention
    val winbackLastSentAt: Flow<Long> =
        context.dataStore.data.map { it[WINBACK_LAST_SENT_AT] ?: 0L }

    suspend fun setWinbackSent(atMillis: Long = System.currentTimeMillis()) {
        context.dataStore.edit { it[WINBACK_LAST_SENT_AT] = atMillis }
    }

    /** Master switch for win-back + Sunday introspection (default on). */
    val retentionRemindersEnabled: Flow<Boolean> =
        context.dataStore.data.map { it[RETENTION_REMINDERS_ENABLED] ?: true }

    suspend fun setRetentionRemindersEnabled(on: Boolean) {
        context.dataStore.edit { it[RETENTION_REMINDERS_ENABLED] = on }
    }

    // Retention copy: defaults live here; the growth/UI slice may
    // override the wording without touching worker code.
    val winbackTitle: Flow<String> =
        context.dataStore.data.map { it[WINBACK_TITLE] ?: DEFAULT_WINBACK_TITLE }

    val winbackBody: Flow<String> =
        context.dataStore.data.map { it[WINBACK_BODY] ?: DEFAULT_WINBACK_BODY }

    suspend fun setWinbackCopy(title: String, body: String) {
        context.dataStore.edit {
            it[WINBACK_TITLE] = title
            it[WINBACK_BODY] = body
        }
    }

    val introspectionTitle: Flow<String> =
        context.dataStore.data.map { it[INTROSPECTION_TITLE] ?: DEFAULT_INTROSPECTION_TITLE }

    val introspectionBody: Flow<String> =
        context.dataStore.data.map { it[INTROSPECTION_BODY] ?: DEFAULT_INTROSPECTION_BODY }

    suspend fun setIntrospectionCopy(title: String, body: String) {
        context.dataStore.edit {
            it[INTROSPECTION_TITLE] = title
            it[INTROSPECTION_BODY] = body
        }
    }

    // ------------------------------------------------- Kriyaba AI (v0.6.0)
    /**
     * AI-companion consent (Go-Live R9): false until the
     * practitioner taps Begin on the consent card. While false,
     * Talk with Kriyaba answers only from the on-device library
     * and nothing leaves the phone. Revocable in Settings.
     */
    val kriyabaConsent: Flow<Boolean> =
        context.dataStore.data.map { it[KRIYABA_CONSENT] ?: false }

    suspend fun setKriyabaConsent(on: Boolean) {
        context.dataStore.edit { it[KRIYABA_CONSENT] = on }
    }

    /**
     * Server questions used today: (local date "yyyy-MM-dd", count).
     * Only questions that reached the server are counted; the cap
     * arithmetic lives in [KriyabaFreeCap].
     */
    val kriyabaUsage: Flow<Pair<String, Int>> =
        context.dataStore.data.map { prefs ->
            (prefs[KRIYABA_Q_DATE] ?: "") to (prefs[KRIYABA_Q_COUNT] ?: 0)
        }

    /** Records one counted question on [today] ("yyyy-MM-dd"). */
    suspend fun recordKriyabaQuestion(today: String) {
        context.dataStore.edit { prefs ->
            val (date, count) = KriyabaFreeCap.afterQuestion(
                prefs[KRIYABA_Q_DATE] ?: "", prefs[KRIYABA_Q_COUNT] ?: 0, today
            )
            prefs[KRIYABA_Q_DATE] = date
            prefs[KRIYABA_Q_COUNT] = count
        }
    }

    /** Kriya Talks heard to the end (shelf shows a gentle check). */
    val kriyaTalksHeard: Flow<Set<String>> =
        context.dataStore.data.map { it[KRIYA_TALKS_HEARD] ?: emptySet() }

    suspend fun markKriyaTalkHeard(talkId: String) {
        context.dataStore.edit { prefs ->
            prefs[KRIYA_TALKS_HEARD] = (prefs[KRIYA_TALKS_HEARD] ?: emptySet()) + talkId
        }
    }

    // ------------------------------------------------ Learn path (v0.7.0)
    /**
     * Completed Learn-path nodes beyond lessons: practice nodes
     * ("practice:<lessonId>") and talk nodes ("talk:<talkId>").
     * Lessons keep [completedLessons]; Kriya Talks keep
     * [kriyaTalksHeard]. See [LearnPath] for the unlock rules.
     */
    val completedPathNodes: Flow<Set<String>> =
        context.dataStore.data.map { it[COMPLETED_PATH_NODES] ?: emptySet() }

    suspend fun markPathNodeComplete(nodeId: String) {
        context.dataStore.edit { prefs ->
            prefs[COMPLETED_PATH_NODES] = (prefs[COMPLETED_PATH_NODES] ?: emptySet()) + nodeId
        }
    }

    suspend fun setPathNodeComplete(nodeId: String, complete: Boolean) {
        context.dataStore.edit { prefs ->
            val current = (prefs[COMPLETED_PATH_NODES] ?: emptySet()).toMutableSet()
            if (complete) current.add(nodeId) else current.remove(nodeId)
            prefs[COMPLETED_PATH_NODES] = current
        }
    }

    // ------------------------------------- Kriya Talk language (v0.7.0)
    /**
     * Talk voice+caption language: "en", "hi" or "off". Default
     * Hindi (Manu's audience; the Hindi voice is the talk's home
     * voice). "off" hides captions and keeps the last voice.
     */
    val kriyaTalkLanguage: Flow<TalkLanguage> =
        context.dataStore.data.map {
            when (it[KRIYA_TALK_LANGUAGE]) {
                "en" -> TalkLanguage.ENGLISH
                "off" -> TalkLanguage.OFF
                else -> TalkLanguage.HINDI
            }
        }

    suspend fun setKriyaTalkLanguage(language: TalkLanguage) {
        context.dataStore.edit {
            it[KRIYA_TALK_LANGUAGE] = when (language) {
                TalkLanguage.ENGLISH -> "en"
                TalkLanguage.HINDI -> "hi"
                TalkLanguage.OFF -> "off"
            }
        }
    }

    // ------------------------------------------- Voice input (v0.7.0)
    /**
     * True once the microphone disclosure has been shown and
     * accepted (Play prominent-disclosure rule). The disclosure is
     * shown again only if this is false.
     */
    val micDisclosureAccepted: Flow<Boolean> =
        context.dataStore.data.map { it[MIC_DISCLOSURE] ?: false }

    suspend fun setMicDisclosureAccepted(accepted: Boolean) {
        context.dataStore.edit { it[MIC_DISCLOSURE] = accepted }
    }

    // ------------------------------------------------- Entitlement (cache)
    val entitlement: Flow<EntitlementCache> =
        context.dataStore.data.map { prefs ->
            EntitlementCache(
                tier = prefs[PREMIUM_TIER] ?: EntitlementCache.TIER_FREE,
                expiryAtMillis = prefs[PREMIUM_EXPIRY_AT] ?: 0L,
                source = prefs[PREMIUM_SOURCE] ?: ""
            )
        }

    /** Convenience: premium active right now, per the cache. */
    val premiumActiveCached: Flow<Boolean> =
        entitlement.map { it.isActive(System.currentTimeMillis()) }

    suspend fun setEntitlement(tier: String, expiryAtMillis: Long, source: String) {
        context.dataStore.edit {
            it[PREMIUM_TIER] = tier
            it[PREMIUM_EXPIRY_AT] = expiryAtMillis
            it[PREMIUM_SOURCE] = source
        }
    }

    companion object {
        const val DEFAULT_WINBACK_TITLE = "The cushion is still here"
        const val DEFAULT_WINBACK_BODY =
            "No debt, no catching up. Three quiet minutes of Hong-Sau, whenever you are ready."
        const val DEFAULT_INTROSPECTION_TITLE = "Sunday introspection"
        const val DEFAULT_INTROSPECTION_BODY =
            "Look back over the week with kind eyes. What did your sittings teach you?"

        const val VOICE_RECORDED = "recorded"
        const val VOICE_DEVICE = "device"

        private val VOICE_ON = booleanPreferencesKey("voice_on")
        private val VOICE_SOURCE = stringPreferencesKey("voice_source")
        private val SOUND_ON = booleanPreferencesKey("sound_on")
        private val TOTAL_SESSIONS = intPreferencesKey("total_sessions")
        private val TOTAL_MINUTES = intPreferencesKey("total_minutes")
        private val DAY_LOG = stringPreferencesKey("day_log")
        private val SILENCE_MINUTES = intPreferencesKey("silence_minutes")
        // Legacy v0.1.0 plaintext diary key — read once for migration, then erased.
        private val DIARY = stringPreferencesKey("diary")
        private val ROUTINES = stringPreferencesKey("routines")
        private val PRESENCE_ON = booleanPreferencesKey("presence_on")
        private val PRESENCE_TIMES = stringPreferencesKey("presence_times")
        private val COMPLETED_LESSONS = stringSetPreferencesKey("completed_lessons")
        private val SIT_TOGETHER_REMINDER = booleanPreferencesKey("sit_together_reminder")
        // v0.2.0
        private val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        private val GOAL = stringPreferencesKey("goal")
        private val PREFERRED_SIT_TIME = stringPreferencesKey("preferred_sit_time")
        private val LANGUAGE = stringPreferencesKey("language")
        private val VOICE_VOLUME = floatPreferencesKey("voice_volume")
        private val AMBIENCE_VOLUME = floatPreferencesKey("ambience_volume")
        private val AMBIENCE_ENABLED = booleanPreferencesKey("ambience_enabled")
        private val AMBIENCE_TYPE = stringPreferencesKey("ambience_type")
        private val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        private val REDUCED_MOTION = stringPreferencesKey("reduced_motion")
        private val FIRST_SIT_AT = longPreferencesKey("first_sit_at")
        private val LAST_SIT_AT = longPreferencesKey("last_sit_at")
        private val LAST_SIT_DATE = stringPreferencesKey("last_sit_date")
        private val CHAIN_TAPS = intPreferencesKey("chain_taps")
        private val SANKALPA_START_AT = longPreferencesKey("sankalpa_start_at")
        private val SANKALPA_OFFERINGS = intPreferencesKey("sankalpa_offerings")
        private val SANKALPA_LAST_OFFERING_DATE = stringPreferencesKey("sankalpa_last_offering_date")
        private val WINBACK_LAST_SENT_AT = longPreferencesKey("winback_last_sent_at")
        private val RETENTION_REMINDERS_ENABLED = booleanPreferencesKey("retention_reminders_enabled")
        private val WINBACK_TITLE = stringPreferencesKey("winback_title")
        private val WINBACK_BODY = stringPreferencesKey("winback_body")
        private val INTROSPECTION_TITLE = stringPreferencesKey("introspection_title")
        private val INTROSPECTION_BODY = stringPreferencesKey("introspection_body")
        // v0.5.0 — TokenVault ciphertext of the practitioner profile
        private val PROFILE_V050 = stringPreferencesKey("profile_v050")
        // v0.6.0 — Kriyaba AI companion consent + free-question counter
        private val KRIYABA_CONSENT = booleanPreferencesKey("kriyaba_consent")
        private val KRIYABA_Q_DATE = stringPreferencesKey("kriyaba_q_date")
        private val KRIYABA_Q_COUNT = intPreferencesKey("kriyaba_q_count")
        private val KRIYA_TALKS_HEARD = stringSetPreferencesKey("kriya_talks_heard")
        private val COMPLETED_PATH_NODES = stringSetPreferencesKey("completed_path_nodes")
        private val KRIYA_TALK_LANGUAGE = stringPreferencesKey("kriya_talk_language")
        private val MIC_DISCLOSURE = booleanPreferencesKey("mic_disclosure_accepted")
        private val PREMIUM_TIER = stringPreferencesKey("premium_tier")
        private val PREMIUM_EXPIRY_AT = longPreferencesKey("premium_expiry_at")
        private val PREMIUM_SOURCE = stringPreferencesKey("premium_source")
    }
}
