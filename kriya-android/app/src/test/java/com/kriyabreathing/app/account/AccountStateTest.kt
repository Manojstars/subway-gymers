package com.kriyabreathing.app.account

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v0.3.0 optional account: state transitions + identity seam + token parsing. */
class AccountStateTest {

    private val profile = AccountProfile(
        sub = "108234567890123456789",
        email = "sadhaka@example.com",
        name = "Asha Sadhaka",
        avatarUrl = "https://example.com/avatar.jpg",
        signedInAtMillis = 1_700_000_000_000L
    )

    @Test
    fun `signed out to signing in to signed in`() {
        var state: AccountState = AccountState.SignedOut
        state = AccountReducer.reduce(state, AccountEvent.SignInStarted)
        assertEquals(AccountState.SigningIn, state)
        state = AccountReducer.reduce(state, AccountEvent.SignInSucceeded(profile))
        assertEquals(AccountState.SignedIn(profile), state)
    }

    @Test
    fun `sign out returns to signed out`() {
        val state = AccountReducer.reduce(
            AccountState.SignedIn(profile), AccountEvent.SignedOut
        )
        assertEquals(AccountState.SignedOut, state)
    }

    @Test
    fun `account deletion returns to signed out`() {
        val state = AccountReducer.reduce(
            AccountState.SignedIn(profile), AccountEvent.AccountDeleted
        )
        assertEquals(AccountState.SignedOut, state)
    }

    @Test
    fun `failed sign-in from signed out surfaces failure`() {
        val state = AccountReducer.reduce(
            AccountState.SigningIn, AccountEvent.SignInFailed("cancelled")
        )
        assertEquals(AccountState.SignInFailed("cancelled"), state)
    }

    @Test
    fun `failed re-auth never signs out an existing account`() {
        val state = AccountReducer.reduce(
            AccountState.SignedIn(profile), AccountEvent.SignInFailed("network")
        )
        assertEquals(AccountState.SignedIn(profile), state)
    }

    @Test
    fun `entitlement identity is the google sub and never claims server verification`() {
        val signedIn = LocalEntitlementIdentity(profile)
        assertEquals(profile.sub, signedIn.accountId)
        assertFalse(signedIn.serverVerified)
        val signedOut = LocalEntitlementIdentity(null)
        assertNull(signedOut.accountId)
        assertFalse(signedOut.serverVerified)
    }

    private val aud = "631250408398-test.apps.googleusercontent.com"
    private val now = 1_700_000_000_000L
    private val expSec = 1_700_003_600L // now + 1h

    private fun payload(
        aud: String = this.aud,
        iss: String = "https://accounts.google.com",
        exp: Long = expSec,
        verified: Boolean = true
    ) = """
        {"iss":"$iss","aud":"$aud","exp":$exp,"sub":"108234567890123456789",
         "email":"sadhaka@example.com","name":"Asha Sadhaka",
         "picture":"https://example.com/avatar.jpg","email_verified":$verified}
    """.trimIndent()

    @Test
    fun `valid id token payload parses to a display profile`() {
        val parsed = IdTokenProfileParser.parse(payload(), now, aud)
        assertEquals(
            profile.copy(signedInAtMillis = now, expiresAtMillis = expSec * 1000L),
            parsed
        )
    }

    @Test
    fun `token minted for another app is rejected`() {
        assertNull(IdTokenProfileParser.parse(payload(aud = "other-app"), now, aud))
    }

    @Test
    fun `token from an untrusted issuer is rejected`() {
        assertNull(IdTokenProfileParser.parse(payload(iss = "https://evil.example"), now, aud))
    }

    @Test
    fun `expired token is rejected`() {
        assertNull(IdTokenProfileParser.parse(payload(exp = expSec - 7200), now, aud))
    }

    @Test
    fun `unverified email is rejected`() {
        assertNull(IdTokenProfileParser.parse(payload(verified = false), now, aud))
    }

    @Test
    fun `payload without sub or email is rejected`() {
        val base = """"iss":"https://accounts.google.com","aud":"$aud","exp":$expSec,"email_verified":true"""
        assertNull(IdTokenProfileParser.parse("""{$base,"email":"a@b.c"}""", now, aud))
        assertNull(IdTokenProfileParser.parse("""{$base,"sub":"123"}""", now, aud))
        assertNull(IdTokenProfileParser.parse("""{}""", now, aud))
    }

    @Test
    fun `name falls back to email local part and initial is derived`() {
        val parsed = IdTokenProfileParser.parse(
            """{"iss":"accounts.google.com","aud":"$aud","exp":$expSec,"sub":"9","email":"krishna@example.com","email_verified":"true"}""",
            now, aud
        )
        assertEquals("krishna", parsed?.name)
        assertEquals("K", parsed?.initial)
        assertNull(parsed?.avatarUrl)
    }

    @Test
    fun `profile staleness follows token expiry`() {
        val fresh = profile.copy(expiresAtMillis = now + 1000)
        assertFalse(fresh.isStale(now))
        assertTrue(fresh.isStale(now + 1000))
        assertFalse(profile.copy(expiresAtMillis = 0L).isStale(now + 999_999))
    }

    @Test
    fun `sign-in started from failed state retries cleanly`() {
        val state = AccountReducer.reduce(
            AccountState.SignInFailed("x"), AccountEvent.SignInStarted
        )
        assertEquals(AccountState.SigningIn, state)
        assertTrue(state !is AccountState.SignedIn)
    }
}
