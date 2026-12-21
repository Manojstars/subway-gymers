package com.kriyabreathing.app.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Real-time streaming (v0.7.0): SSE parsing, sentence-by-sentence
 * delivery, the one-retry rule, consent-before-network on the
 * streaming path (the mic path funnels through the same gates),
 * and honest library fallback.
 */
class KriyabaStreamTest {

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

    /** Scripted streaming transport: replays events, or fails. */
    private class FakeStreamTransport(
        var events: List<SseEvent> = emptyList(),
        var code: Int = 200,
        var failAfterEvents: Int = -1, // throw after N events (-1 = never)
        var failuresBeforeSuccess: Int = 0
    ) : KriyabaStreamTransport {
        var calls = 0
        override fun postStream(
            path: String,
            jsonBody: String,
            onEvent: (SseEvent) -> Unit
        ): Int {
            calls++
            assertEquals("/api/chat/stream", path)
            if (failuresBeforeSuccess > 0) {
                failuresBeforeSuccess--
                throw java.io.IOException("transient")
            }
            events.forEachIndexed { i, ev ->
                if (failAfterEvents >= 0 && i >= failAfterEvents) {
                    throw java.io.IOException("stream died")
                }
                onEvent(ev)
            }
            if (failAfterEvents >= 0 && events.size <= failAfterEvents) {
                throw java.io.IOException("stream died")
            }
            return code
        }
    }

    private fun sentence(text: String) =
        SseEvent("sentence", """{"text": "$text"}""")

    private fun done(fallback: Boolean = false) =
        SseEvent("done", """{"session_id":"s","model":"m","fallback":$fallback,"filter":null}""")

    private fun client(t: KriyabaStreamTransport) = KriyabaClient(
        transport = KriyabaTransport { _, _ -> 200 to "{}" },
        streamTransport = t,
        sessionId = "test-session"
    )

    @Test
    fun `sse parser handles events, comments and multi-line data`() {
        val parser = SseParser()
        val events = mutableListOf<SseEvent>()
        listOf(
            ": keep-alive",
            "event: sentence",
            """data: {"text": "Fear not,""",
            """data: "beta."}""",
            "",
            "event: done",
            """data: {"fallback": false}""",
            ""
        ).forEach { line -> parser.feed(line)?.let(events::add) }
        assertEquals(2, events.size)
        assertEquals("sentence", events[0].event)
        assertEquals("""{"text": "Fear not,""" + "\n" + """"beta."}""", events[0].data)
        assertEquals("done", events[1].event)
    }

    @Test
    fun `sentences stream in order and join into the reply`() = runBlocking {
        val t = FakeStreamTransport(
            events = listOf(sentence("Fear not."), sentence("Sit gently."), done())
        )
        val spoken = mutableListOf<String>()
        val r = client(t).askStreaming(
            "I feel anxious", true, "", 0, "2026-12-15", false, excerpts
        ) { spoken += it }
        assertEquals(listOf("Fear not.", "Sit gently."), spoken)
        assertTrue(r is KriyabaStreamResult.Online)
        assertEquals("Fear not. Sit gently.", (r as KriyabaStreamResult.Online).reply)
        assertEquals(1, t.calls)
    }

    @Test
    fun `no consent means no stream call - the mic path shares the gate`() = runBlocking {
        val t = FakeStreamTransport(events = listOf(sentence("Fear not."), done()))
        val r = client(t).askStreaming(
            "What is Hong-Sau?", false, "", 0, "2026-12-15", false, excerpts
        ) {}
        assertEquals(KriyabaStreamResult.ConsentRequired, r)
        assertEquals(0, t.calls)
    }

    @Test
    fun `free cap blocks streaming without a network call`() = runBlocking {
        val t = FakeStreamTransport(events = listOf(sentence("Fear not."), done()))
        val r = client(t).askStreaming(
            "One more?", true, "2026-12-15", 5, "2026-12-15", false, excerpts
        ) {}
        assertEquals(KriyabaStreamResult.CapReached, r)
        assertEquals(0, t.calls)
    }

    @Test
    fun `one retry heals a transient failure before the first sentence`() = runBlocking {
        val t = FakeStreamTransport(
            events = listOf(sentence("Fear not."), done()),
            failuresBeforeSuccess = 1
        )
        val spoken = mutableListOf<String>()
        val r = client(t).askStreaming(
            "I feel anxious", true, "", 0, "2026-12-15", false, excerpts
        ) { spoken += it }
        assertEquals(2, t.calls)
        assertEquals(listOf("Fear not."), spoken)
        assertTrue(r is KriyabaStreamResult.Online)
    }

    @Test
    fun `two failures fall back to the cited library`() = runBlocking {
        val t = FakeStreamTransport(failuresBeforeSuccess = 5)
        val r = client(t).askStreaming(
            "What is Hong-Sau breath?", true, "", 0, "2026-12-15", false, excerpts
        ) {}
        assertEquals(2, t.calls) // exactly one retry, never more
        assertTrue(r is KriyabaStreamResult.Offline)
        val offline = r as KriyabaStreamResult.Offline
        assertEquals(KriyabaOfflineReason.NETWORK, offline.reason)
        assertTrue(offline.answer is KbAnswer.FromSources)
    }

    @Test
    fun `mid-stream failure after sentences never retries or duplicates`() = runBlocking {
        val t = FakeStreamTransport(
            events = listOf(sentence("Fear not."), sentence("Sit gently."), done()),
            failAfterEvents = 1
        )
        val spoken = mutableListOf<String>()
        val r = client(t).askStreaming(
            "I feel anxious", true, "", 0, "2026-12-15", false, excerpts
        ) { spoken += it }
        assertEquals(1, t.calls)
        assertEquals(listOf("Fear not."), spoken)
        assertTrue(r is KriyabaStreamResult.Online)
        assertEquals("Fear not.", (r as KriyabaStreamResult.Online).reply)
        // v0.8.1: a stream that died before done is partial, so the
        // UI can honestly offer Continue.
        assertTrue((r as KriyabaStreamResult.Online).partial)
    }

    @Test
    fun `completed stream is not partial`() = runBlocking {
        val t = FakeStreamTransport(
            events = listOf(sentence("Fear not."), done())
        )
        val r = client(t).askStreaming(
            "I feel anxious", true, "", 0, "2026-12-15", false, excerpts
        ) {}
        assertTrue(r is KriyabaStreamResult.Online)
        assertFalse((r as KriyabaStreamResult.Online).partial)
    }

    @Test
    fun `rate limit falls back without a retry`() = runBlocking {
        val t = FakeStreamTransport(code = 429)
        val r = client(t).askStreaming(
            "What is Hong-Sau breath?", true, "", 0, "2026-12-15", false, excerpts
        ) {}
        assertEquals(1, t.calls)
        assertTrue(r is KriyabaStreamResult.Offline)
        assertEquals(
            KriyabaOfflineReason.RATE_LIMITED,
            (r as KriyabaStreamResult.Offline).reason
        )
    }

    @Test
    fun `server fallback flag carries through the stream`() = runBlocking {
        val t = FakeStreamTransport(
            events = listOf(sentence("Rest in the silence."), done(fallback = true))
        )
        val r = client(t).askStreaming(
            "I feel anxious", true, "", 0, "2026-12-15", false, excerpts
        ) {}
        assertTrue(r is KriyabaStreamResult.Online)
        assertTrue((r as KriyabaStreamResult.Online).serverFallback)
    }
}
