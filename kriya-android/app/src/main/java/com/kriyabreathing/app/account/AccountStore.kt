package com.kriyabreathing.app.account

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.accountDataStore by preferencesDataStore(name = "kriya_account")

/**
 * On-device account profile storage (v0.3.0). Holds only the Google
 * display profile (sub/email/name/avatar URL) — never tokens, never
 * diary or practice data. A separate DataStore file so account
 * deletion wipes the account cleanly alongside Prefs.clearAllData().
 */
class AccountStore(private val context: Context) {

    val profile: Flow<AccountProfile?> = context.accountDataStore.data.map { p ->
        val sub = p[SUB] ?: return@map null
        val email = p[EMAIL] ?: return@map null
        AccountProfile(
            sub = sub,
            email = email,
            name = p[NAME] ?: email.substringBefore('@'),
            avatarUrl = p[AVATAR],
            signedInAtMillis = p[SIGNED_IN_AT] ?: 0L,
            expiresAtMillis = p[EXPIRES_AT] ?: 0L
        )
    }

    suspend fun save(profile: AccountProfile) {
        context.accountDataStore.edit { p ->
            p[SUB] = profile.sub
            p[EMAIL] = profile.email
            p[NAME] = profile.name
            profile.avatarUrl?.let { p[AVATAR] = it } ?: p.remove(AVATAR)
            p[SIGNED_IN_AT] = profile.signedInAtMillis
            p[EXPIRES_AT] = profile.expiresAtMillis
        }
    }

    suspend fun clear() {
        context.accountDataStore.edit { it.clear() }
    }

    private companion object {
        val SUB = stringPreferencesKey("google_sub")
        val EMAIL = stringPreferencesKey("email")
        val NAME = stringPreferencesKey("name")
        val AVATAR = stringPreferencesKey("avatar_url")
        val SIGNED_IN_AT = longPreferencesKey("signed_in_at")
        val EXPIRES_AT = longPreferencesKey("expires_at")
    }
}
