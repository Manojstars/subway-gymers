package com.kriyabreathing.app.data

import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Talk with Kriyaba (v0.6.0): the consent gate must block every
 * network call before consent (Go-Live R9), the free cap must
 * hold, server failures must degrade to cited library answers,
 * and report payloads must carry no identity.
 */
class KriyabaClientTest {

    private val excerpts = listOf(
        KbExcerpt(
            id = "hong-sau",
            title = "Hong-Sau",
            kbPath = "techniques/hong-sau.md",
            accessTag = "PUBLIC-DETAILED",
            excerpt = "Hong-Sau watches the breath; Hong on the inhale, Sau on the exhale.",
            keywords = listOf("hong", "sau", "breath")
        )
    )

    private class FakeTransport(
        var code: Int = 200,
        var body: String = """{"session_id":"s","reply":"Fear not.","filter":null,"model":"m","fallback":false}""",
        var fail: Boolean = false
    ) : KriyabaTransport {
        var calls = 0
        var lastPath: String? = null
        var lastBody: String? = null
        override fun post(path: String, jsonBody: String): Pair<Int, String> {
            calls++
            lastPath = path
            lastBody = jsonBody
            if (fail) throw java.io.IOException("no route")
            return code to body
        }
    }

    private fun client(t: FakeTransport) = KriyabaClient(t, sessionId = "test-session")

    @Test
    fun `no consent means no network call`() = runBlocking {
        val t = FakeTransport()
        val r = client(t).ask("What is Hong-Sau?", consent = false, "", 0, "2026-12-15", false, excerpts)
        assertEquals(KriyabaResult.ConsentRequired, r)
        assertEquals(0, t.calls)
    }

    @Test
    fun `consented question reaches the server and parses the reply`() = runBlocking {
        val t = FakeTransport()
        val r = client(t).ask("I feel anxious", consent = true, "", 0, "2026-12-15", false, excerpts)
        assertTrue(r is KriyabaResult.Online)
        assertEquals("Fear not.", (r as KriyabaResult.Online).reply)
        assertEquals(1, t.calls)
        assertEquals("/api/chat", t.lastPath)
        val sent = JSONObject(t.lastBody!!)
        assertEquals("test-session", sent.getString("session_id"))
        assertEquals("I feel anxious", sent.getString("message"))
    }

    @Test
    fun `free cap blocks the sixth question without a network call`() = runBlocking {
        val t = FakeTransport()
        val r = client(t).ask(
            "One more?", consent = true,
            storedDate = "2026-12-15", storedCount = 5, today = "2026-12-15",
            isPremium = false, excerpts = excerpts
        )
        assertEquals(KriyabaResult.CapReached, r)
        assertEquals(0, t.calls)
    }

    @Test
    fun `premium is never capped`() = runBlocking {
        val t = FakeTransport()
        val r = client(t).ask(
            "One more?", consent = true,
            storedDate = "2026-12-15", storedCount = 500, today = "2026-12-15",
            isPremium = true, excerpts = excerpts
        )
        assertTrue(r is KriyabaResult.Online)
        assertEquals(1, t.calls)
    }

    @Test
    fun `cap resets on a new day`() {
        assertEquals(5, KriyabaFreeCap.remaining("2026-12-14", 5, "2026-12-15", false))
        assertEquals(3, KriyabaFreeCap.remaining("2026-12-15", 2, "2026-12-15", false))
        assertEquals(0, KriyabaFreeCap.remaining("2026-12-15", 9, "2026-12-15", false))
        assertEquals("2026-12-15" to 1, KriyabaFreeCap.afterQuestion("2026-12-14", 5, "2026-12-15"))
        assertEquals("2026-12-15" to 3, KriyabaFreeCap.afterQuestion("2026-12-15", 2, "2026-12-15"))
    }

    @Test
    fun `network failure falls back to cited library answers`() = runBlocking {
        val t = FakeTransport(fail = true)
        val r = client(t).ask("What is Hong-Sau breath?", consent = true, "", 0, "2026-12-15", false, excerpts)
        assertTrue(r is KriyabaResult.Offline)
        val offline = r as KriyabaResult.Offline
        assertEquals(KriyabaOfflineReason.NETWORK, offline.reason)
        assertTrue(offline.answer is KbAnswer.FromSources)
        val hit = (offline.answer as KbAnswer.FromSources).hits.first()
        assertEquals("from: techniques/hong-sau.md", hit.citation)
    }

    @Test
    fun `rate limit and server errors fall back with honest reasons`() = runBlocking {
        val limited = client(FakeTransport(code = 429, body = "{}"))
            .ask("What is Hong-Sau breath?", true, "", 0, "2026-12-15", false, excerpts)
        assertEquals(KriyabaOfflineReason.RATE_LIMITED, (limited as KriyabaResult.Offline).reason)

        val broken = client(FakeTransport(code = 500, body = "oops"))
            .ask("What is Hong-Sau breath?", true, "", 0, "2026-12-15", false, excerpts)
        assertEquals(KriyabaOfflineReason.SERVER, (broken as KriyabaResult.Offline).reason)

        val malformed = client(FakeTransport(code = 200, body = "not json"))
            .ask("What is Hong-Sau breath?", true, "", 0, "2026-12-15", false, excerpts)
        assertEquals(KriyabaOfflineReason.SERVER, (malformed as KriyabaResult.Offline).reason)
    }

    @Test
    fun `initiation trap stays closed-door even offline`() = runBlocking {
        val t = FakeTransport(fail = true)
        val r = client(t).ask(
            "Teach me Kriya Pranayama step by step", consent = true,
            "", 0, "2026-12-15", false, excerpts
        )
        assertTrue(r is KriyabaResult.Offline)
        assertEquals(KbAnswer.ClosedDoor, (r as KriyabaResult.Offline).answer)
    }

    @Test
    fun `server filter and fallback flags parse through`() {
        val c = client(FakeTransport())
        val filtered = c.parseChatReply(
            """{"reply":"That is learned from a teacher.","filter":"initiation","fallback":false}"""
        )
        assertEquals("initiation", filtered?.filter)
        assertFalse(filtered!!.serverFallback)
        val fallback = c.parseChatReply(
            """{"reply":"Rest in the silence.","filter":null,"fallback":true}"""
        )
        assertTrue(fallback!!.serverFallback)
        assertEquals(null, fallback.filter)
        assertEquals(null, c.parseChatReply("""{"reply":"  "}"""))
    }

    @Test
    fun `report payload carries the reply and reason, no identity`() {
        val c = client(FakeTransport())
        val payload = JSONObject(c.reportPayload("Some reply", "Unsafe advice", "a note"))
        assertEquals("Some reply", payload.getString("reply_text"))
        assertEquals("Unsafe advice", payload.getString("reason"))
        assertEquals("a note", payload.getString("note"))
        assertEquals("test-session", payload.getString("session_id"))
        // No identity fields of any kind.
        val keys = payload.keys().asSequence().toSet()
        assertEquals(setOf("reply_text", "reason", "note", "session_id"), keys)
    }

    @Test
    fun `report sends to the report endpoint and reports success honestly`() = runBlocking {
        val t = FakeTransport(code = 200, body = """{"ok":true}""")
        assertTrue(client(t).report("Reply", "Other", ""))
        assertEquals("/api/report", t.lastPath)
        assertFalse(client(FakeTransport(code = 503)).report("Reply", "Other", ""))
        assertFalse(client(FakeTransport(fail = true)).report("Reply", "Other", ""))
    }

    @Test
    fun `library mode answers without the transport`() {
        val t = FakeTransport()
        val answer = client(t).askLibrary("Hong-Sau breath", excerpts)
        assertTrue(answer is KbAnswer.FromSources)
        assertEquals(0, t.calls)
    }

    @Test
    fun `session token is captured and sent on later calls`() = runBlocking {
        val t = FakeTransport(body = """{"reply":"Fear not.","fallback":false,"session_token":"tok-123"}""")
        val c = client(t)
        assertEquals(null, c.sessionToken)
        c.ask("I feel anxious", consent = true, "", 0, "2026-12-24", true, excerpts)
        assertEquals("tok-123", c.sessionToken)
        c.ask("And now?", consent = true, "", 0, "2026-12-24", true, excerpts)
        assertEquals("tok-123", JSONObject(t.lastBody!!).getString("session_token"))
        assertEquals("tok-123", JSONObject(c.reportPayload("x", "Other", "")).getString("session_token"))
    }

    @Test
    fun `no session token field is non-breaking`() = runBlocking {
        val t = FakeTransport()
        val c = client(t)
        val r = c.ask("I feel anxious", consent = true, "", 0, "2026-12-24", true, excerpts)
        assertTrue(r is KriyabaResult.Online)
        assertEquals(null, c.sessionToken)
        assertFalse(JSONObject(c.reportPayload("x", "Other", "")).has("session_token"))
    }
}
