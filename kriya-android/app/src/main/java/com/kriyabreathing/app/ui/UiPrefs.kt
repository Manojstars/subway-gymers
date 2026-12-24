package com.kriyabreathing.app.ui

import android.content.Context
import android.content.SharedPreferences
import java.time.LocalDate

/**
 * UI-slice preferences (v0.2.0), kept in a UI-owned SharedPreferences file
 * because `data/Prefs.kt` is owned by the platform slice in this build.
 * Parent integration may migrate these keys into Prefs/DataStore later;
 * every read here is defensive with a sensible default. Nothing leaves
 * the device. See UI-INTEGRATION-NOTES-V020.md.
 */
object UiPrefs {
    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences("kriya_ui_v020", Context.MODE_PRIVATE)

    // Onboarding
    fun onboardingDone(context: Context): Boolean = prefs(context).getBoolean("onboarding_done", false)
    fun setOnboardingDone(context: Context, done: Boolean) = prefs(context).edit().putBoolean("onboarding_done", done).apply()
    fun goal(context: Context): String = prefs(context).getString("goal", "") ?: ""
    fun setGoal(context: Context, goal: String) = prefs(context).edit().putString("goal", goal).apply()
    fun sitTime(context: Context): String = prefs(context).getString("sit_time", "07:00") ?: "07:00"
    fun setSitTime(context: Context, time: String) = prefs(context).edit().putString("sit_time", time).apply()

    // Session experience
    fun sessionDark(context: Context): Boolean = prefs(context).getBoolean("session_dark", true)
    fun setSessionDark(context: Context, dark: Boolean) = prefs(context).edit().putBoolean("session_dark", dark).apply()
    fun hapticsOn(context: Context): Boolean = prefs(context).getBoolean("haptics_on", false)
    fun setHapticsOn(context: Context, on: Boolean) = prefs(context).edit().putBoolean("haptics_on", on).apply()
    fun ambience(context: Context): String = prefs(context).getString("ambience", "none") ?: "none"
    fun setAmbience(context: Context, value: String) = prefs(context).edit().putString("ambience", value).apply()
    fun ambienceVolume(context: Context): Float = prefs(context).getFloat("ambience_volume", 0.5f)
    fun setAmbienceVolume(context: Context, v: Float) = prefs(context).edit().putFloat("ambience_volume", v).apply()
    fun voiceVolume(context: Context): Float = prefs(context).getFloat("voice_volume", 0.8f)
    fun setVoiceVolume(context: Context, v: Float) = prefs(context).edit().putFloat("voice_volume", v).apply()

    // World chanting (v0.9.0): the environment + procedural chant
    // that breathes with Babaji. On by default at a gentle level;
    // mute silences world chanting and the ambience bed together.
    fun worldChantingOn(context: Context): Boolean =
        prefs(context).getBoolean("world_chanting_on", true)
    fun setWorldChantingOn(context: Context, on: Boolean) =
        prefs(context).edit().putBoolean("world_chanting_on", on).apply()
    fun worldChantingLevel(context: Context): Float =
        prefs(context).getFloat("world_chanting_level", 0.55f).coerceIn(0f, 1f)
    fun setWorldChantingLevel(context: Context, v: Float) =
        prefs(context).edit().putFloat("world_chanting_level", v.coerceIn(0f, 1f)).apply()
    fun ambienceMuted(context: Context): Boolean =
        prefs(context).getBoolean("ambience_muted", false)
    fun setAmbienceMuted(context: Context, muted: Boolean) =
        prefs(context).edit().putBoolean("ambience_muted", muted).apply()

    // Growth: free Sat Kriya taste, soft-paywall moments, funnel counters
    fun satKriyaTasteUsed(context: Context): Boolean = prefs(context).getBoolean("satkriya_taste_used", false)
    fun setSatKriyaTasteUsed(context: Context) = prefs(context).edit().putBoolean("satkriya_taste_used", true).apply()
    fun sitTogetherDone(context: Context): Boolean = prefs(context).getBoolean("sit_together_done", false)
    fun setSitTogetherDone(context: Context) = prefs(context).edit().putBoolean("sit_together_done", true).apply()
    fun paywallAfterThirdShown(context: Context): Boolean = prefs(context).getBoolean("paywall_3rd_shown", false)
    fun setPaywallAfterThirdShown(context: Context) = prefs(context).edit().putBoolean("paywall_3rd_shown", true).apply()
    fun bumpCounter(context: Context, key: String) {
        val p = prefs(context); p.edit().putInt("counter_$key", p.getInt("counter_$key", 0) + 1).apply()
    }
    fun counter(context: Context, key: String): Int = prefs(context).getInt("counter_$key", 0)

    // Sankalpa Offering (40 offerings, never a broken chain)
    fun sankalpaStart(context: Context): LocalDate? =
        prefs(context).getString("sankalpa_start", null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    fun startSankalpa(context: Context) = prefs(context).edit()
        .putString("sankalpa_start", LocalDate.now().toString()).putInt("sankalpa_offerings", 0).putBoolean("sankalpa_released", false).apply()
    fun sankalpaOfferings(context: Context): Int = prefs(context).getInt("sankalpa_offerings", 0)
    fun addSankalpaOffering(context: Context) {
        if (sankalpaStart(context) == null) return
        val p = prefs(context)
        p.edit().putInt("sankalpa_offerings", (p.getInt("sankalpa_offerings", 0) + 1).coerceAtMost(40)).apply()
    }
    fun clearSankalpa(context: Context) = prefs(context).edit().remove("sankalpa_start").putInt("sankalpa_offerings", 0).putBoolean("sankalpa_released", true).apply()
    fun sankalpaReleased(context: Context): Boolean = prefs(context).getBoolean("sankalpa_released", false)
    fun setSankalpaReleased(context: Context, released: Boolean) = prefs(context).edit().putBoolean("sankalpa_released", released).apply()

    // Guide-voice / UI language mirror (v0.7.4). Prefs (DataStore)
    // stays the source of truth; this synchronous copy lets
    // MainActivity.attachBaseContext apply the chosen locale before
    // the first frame, so values-hi strings actually surface when
    // Hindi is picked on an English-locale phone. Null = never
    // chosen: the device locale stands.
    fun languageCode(context: Context): String? =
        prefs(context).getString("language_code", null)
    fun setLanguageCode(context: Context, code: String) =
        prefs(context).edit().putString("language_code", if (code == "hi") "hi" else "en").apply()

    // First-session controls hint (v0.7.4): shown once, dismissible.
    fun sessionHintSeen(context: Context): Boolean =
        prefs(context).getBoolean("session_hint_seen", false)
    fun setSessionHintSeen(context: Context) =
        prefs(context).edit().putBoolean("session_hint_seen", true).apply()

    // Screen to restore after a language-change recreate (v0.7.4).
    fun pendingScreen(context: Context): String? =
        prefs(context).getString("pending_screen", null)
    fun setPendingScreen(context: Context, screen: String?) =
        prefs(context).edit().apply {
            if (screen == null) remove("pending_screen") else putString("pending_screen", screen)
        }.apply()

    // Tomorrow-arm (completion chain)
    fun tomorrowArmedFor(context: Context): String? = prefs(context).getString("tomorrow_armed", null)
    fun setTomorrowArmed(context: Context, dateIso: String?) =
        prefs(context).edit().apply { if (dateIso == null) remove("tomorrow_armed") else putString("tomorrow_armed", dateIso) }.apply()
}
