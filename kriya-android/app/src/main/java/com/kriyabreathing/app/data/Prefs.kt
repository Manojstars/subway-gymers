package com.kriyabreathing.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "kriya_prefs")

/**
 * On-device practice data: caution acknowledgements (shown once per gated
 * technique), voice/sound preferences, and the practice journey totals.
 * Nothing leaves the device.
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
        context.dataStore.edit {
            it[TOTAL_SESSIONS] = (it[TOTAL_SESSIONS] ?: 0) + 1
            it[TOTAL_MINUTES] = (it[TOTAL_MINUTES] ?: 0) + (seconds / 60)
        }
    }

    private companion object {
        val VOICE_ON = booleanPreferencesKey("voice_on")
        val SOUND_ON = booleanPreferencesKey("sound_on")
        val TOTAL_SESSIONS = intPreferencesKey("total_sessions")
        val TOTAL_MINUTES = intPreferencesKey("total_minutes")
    }
}
