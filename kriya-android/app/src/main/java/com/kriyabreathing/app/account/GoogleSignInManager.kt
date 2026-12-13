package com.kriyabreathing.app.account

import android.content.Context
import android.util.Base64
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.kriyabreathing.app.R

/**
 * "Sign in with Google" via Android Credential Manager (v0.3.0).
 *
 * Requests an ID token for the app's Google Cloud *web* client ID
 * (R.string.google_web_client_id). Until that string is filled with
 * the real client ID, [isConfigured] is false and the UI explains
 * honestly that sign-in is not configured yet — the same pre-launch
 * pattern as Play Billing products.
 *
 * The token is decoded locally for display only. Server-side
 * verification belongs to the future cotax entitlement mirror; see
 * [EntitlementIdentity]. The raw ID token is never stored.
 */
class GoogleSignInManager(private val context: Context) {

    private val webClientId: String =
        context.getString(R.string.google_web_client_id).trim()

    val isConfigured: Boolean get() = webClientId.isNotEmpty()

    sealed interface Result {
        data class Success(val profile: AccountProfile) : Result
        data class Failure(val message: String) : Result
        data object NotConfigured : Result
    }

    suspend fun signIn(): Result = requestCredential(authorizedOnly = false)

    /**
     * Quiet re-authentication for an expired local profile (audit
     * M3): only accounts that already authorised this app are
     * offered, so the flow completes without an account picker in
     * the common case. Failure leaves the caller to sign out
     * locally and let the user sign in again explicitly.
     */
    suspend fun reauthenticate(): Result = requestCredential(authorizedOnly = true)

    private suspend fun requestCredential(authorizedOnly: Boolean): Result {
        if (!isConfigured) return Result.NotConfigured
        val option = GetGoogleIdOption.Builder()
            .setServerClientId(webClientId)
            .setFilterByAuthorizedAccounts(authorizedOnly)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()
        return try {
            val response = CredentialManager.create(context)
                .getCredential(context, request)
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val profile = decodeProfile(googleCredential.idToken)
                if (profile != null) Result.Success(profile)
                else Result.Failure("Google returned an unreadable sign-in token.")
            } else {
                Result.Failure("Google sign-in returned an unexpected credential.")
            }
        } catch (e: GetCredentialException) {
            Result.Failure(e.message ?: "Google sign-in was cancelled or unavailable.")
        } catch (e: Exception) {
            Result.Failure(e.message ?: "Google sign-in failed.")
        }
    }

    /** Clears the credential-manager state so the next sign-in re-prompts. */
    suspend fun signOut() {
        runCatching {
            CredentialManager.create(context)
                .clearCredentialState(ClearCredentialStateRequest())
        }
    }

    private fun decodeProfile(idToken: String): AccountProfile? {
        val parts = idToken.split('.')
        if (parts.size < 2) return null
        val payload = runCatching {
            String(Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_PADDING), Charsets.UTF_8)
        }.getOrNull() ?: return null
        return IdTokenProfileParser.parse(payload, System.currentTimeMillis(), webClientId)
    }
}
