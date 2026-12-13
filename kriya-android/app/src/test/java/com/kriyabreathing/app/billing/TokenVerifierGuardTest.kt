package com.kriyabreathing.app.billing

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TokenVerifierGuardTest {

    @Test
    fun liveMirrorWithoutPinnedKeyIsRejected() {
        assertFalse(
            EntitlementTokenVerifier.signatureAcceptable("https://example.invalid", "")
        )
    }

    @Test
    fun liveMirrorWithPinnedKeyIsAccepted() {
        assertTrue(
            EntitlementTokenVerifier.signatureAcceptable("https://example.invalid", "AAAA")
        )
    }

    @Test
    fun mirrorOffNeedsNoKey() {
        assertTrue(EntitlementTokenVerifier.signatureAcceptable("", ""))
    }

    @Test
    fun malformedTokensRejected() {
        assertNull(EntitlementTokenVerifier.verify("not-a-token"))
        assertNull(EntitlementTokenVerifier.verify("a.b"))
        assertNull(EntitlementTokenVerifier.verify(""))
    }
}
