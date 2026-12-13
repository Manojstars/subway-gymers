package com.kriyabreathing.app.account

/**
 * Optional-account model (v0.3.0).
 *
 * The account is OPTIONAL forever (lineage-panel rule): the free core —
 * sitting, the free techniques, the diary, Learn Stage 1 — is never
 * gated behind sign-in. A signed-in Google account provides exactly
 * two things: a cross-device identity for Premium entitlement restore,
 * and a seam for future optional sync. The diary is never uploaded.
 *
 * There is no backend yet. The ID token is decoded client-side for
 * display only (name/email/avatar); [EntitlementIdentity] is the seam
 * where the cotax entitlement mirror will later verify the token
 * server-side and key entitlement to the Google `sub`. Nothing here
 * pretends server verification happened.
 */
data class AccountProfile(
    /** Google `sub` — the stable account id. */
    val sub: String,
    val email: String,
    val name: String,
    val avatarUrl: String?,
    val signedInAtMillis: Long,
    /** ID-token `exp` (epoch millis). The local profile is stale after this. */
    val expiresAtMillis: Long = 0L
) {
    /** True when the sign-in that produced this profile has expired. */
    fun isStale(nowMillis: Long): Boolean =
        expiresAtMillis > 0L && nowMillis >= expiresAtMillis

    /** Initial shown in the medallion-style avatar (no network fetch). */
    val initial: String
        get() = (name.trim().firstOrNull() ?: email.trim().firstOrNull() ?: 'K')
            .uppercaseChar().toString()
}

sealed interface AccountState {
    data object SignedOut : AccountState
    data object SigningIn : AccountState
    data class SignedIn(val profile: AccountProfile) : AccountState

    /** Sign-in failed or was dismissed; practice is untouched. */
    data class SignInFailed(val message: String) : AccountState
}

sealed interface AccountEvent {
    data object SignInStarted : AccountEvent
    data class SignInSucceeded(val profile: AccountProfile) : AccountEvent
    data class SignInFailed(val message: String) : AccountEvent
    data object SignedOut : AccountEvent

    /** Account deletion: profile gone, local data wiped by the caller. */
    data object AccountDeleted : AccountEvent
}

/** Pure state transitions — unit-tested (AccountStateTest). */
object AccountReducer {
    fun reduce(state: AccountState, event: AccountEvent): AccountState = when (event) {
        AccountEvent.SignInStarted -> AccountState.SigningIn
        is AccountEvent.SignInSucceeded -> AccountState.SignedIn(event.profile)
        is AccountEvent.SignInFailed ->
            // A failed re-auth must not sign out an existing account.
            if (state is AccountState.SignedIn) state
            else AccountState.SignInFailed(event.message)
        AccountEvent.SignedOut -> AccountState.SignedOut
        AccountEvent.AccountDeleted -> AccountState.SignedOut
    }
}

/**
 * The entitlement-identity seam. Today the identity is local-only:
 * the Google `sub` (when signed in) names whose Premium should be
 * restored; Play Billing remains the purchase source of truth. When
 * the cotax mirror ships, its implementation will verify the ID token
 * server-side and bind the entitlement to this same account id.
 */
interface EntitlementIdentity {
    /** Stable account id for entitlement restore, or null when signed out. */
    val accountId: String?

    /** True only when a server has verified the identity. Never faked. */
    val serverVerified: Boolean
}

class LocalEntitlementIdentity(private val profile: AccountProfile?) : EntitlementIdentity {
    override val accountId: String? get() = profile?.sub
    override val serverVerified: Boolean get() = false
}

/**
 * Parsing + claim validation of a Google ID-token payload (already
 * Base64URL-decoded by the caller). Validates the claims that can
 * be checked client-side (audit M3): `aud` must equal our web
 * client ID, `iss` must be Google, `exp` must be in the future,
 * and `email_verified` must be true. This is still NOT signature
 * verification — that belongs to the future server (see
 * [EntitlementIdentity.serverVerified]) — but a token minted for a
 * different app, by a different issuer, or already expired is
 * rejected here instead of being trusted for display.
 */
object IdTokenProfileParser {

    private val TRUSTED_ISSUERS = setOf(
        "accounts.google.com",
        "https://accounts.google.com"
    )

    fun parse(
        payloadJson: String,
        nowMillis: Long,
        expectedAudience: String
    ): AccountProfile? {
        fun claim(key: String): String? {
            val pattern = Regex("\"$key\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
            val raw = pattern.find(payloadJson)?.groupValues?.get(1) ?: return null
            return raw.replace("\\\"", "\"").replace("\\\\", "\\").replace("\\/", "/")
        }
        fun numericClaim(key: String): Long? =
            Regex("\"$key\"\\s*:\\s*(\\d+)").find(payloadJson)
                ?.groupValues?.get(1)?.toLongOrNull()

        // --- claim validation (fail closed) ---
        val audience = claim("aud") ?: return null
        if (expectedAudience.isNotBlank() && audience != expectedAudience) return null
        val issuer = claim("iss") ?: return null
        if (issuer !in TRUSTED_ISSUERS) return null
        val expSeconds = numericClaim("exp") ?: return null
        val expiresAtMillis = expSeconds * 1000L
        if (expiresAtMillis <= nowMillis) return null
        val emailVerified = claim("email_verified") == "true" ||
            Regex("\"email_verified\"\\s*:\\s*true").containsMatchIn(payloadJson)
        if (!emailVerified) return null

        val sub = claim("sub")?.takeIf { it.isNotBlank() } ?: return null
        val email = claim("email")?.takeIf { it.isNotBlank() } ?: return null
        val name = claim("name")?.takeIf { it.isNotBlank() } ?: email.substringBefore('@')
        return AccountProfile(
            sub = sub,
            email = email,
            name = name,
            avatarUrl = claim("picture"),
            signedInAtMillis = nowMillis,
            expiresAtMillis = expiresAtMillis
        )
    }
}
