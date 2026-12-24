package com.kriyabreathing.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * Talk with Kriyaba (v0.6.0): the live AI companion client.
 *
 * The app is a thin client — the persona, the Knowledge Base
 * grounding and every safety filter live on our server
 * (~/workspace/kriyaba-ai-app); the LLM key never leaves it.
 *
 * Compliance shape (Go-Live Standard R9): no network call happens
 * before the practitioner has consented to the AI companion
 * ([ask] returns [KriyabaResult.ConsentRequired] without touching
 * the transport). With consent off — or the server unreachable —
 * questions are answered on-device by [AskKb] from the bundled
 * library, with citations: the practitioner never hits a dead end
 * and nothing leaves the phone.
 */
object KriyabaConfig {
    /**
     * Kriyaba backend base URL (test builds: Tailscale Funnel path
     * on cotax). TODO(store): swap to the production domain behind
     * Caddy (e.g. https://api.kriyabreathing.com, PQC TLS) before
     * Play submission — Go-Live Standard R4 gate. This constant is
     * the only place the endpoint is named.
     */
    const val BASE_URL = "https://cotax.tail0f1e05.ts.net/kriyaba"

    /** Free questions per day; Premium is unlimited (blueprint §7). */
    const val FREE_DAILY_QUESTIONS = 5

    /** Shown wherever Kriyaba speaks; one string, easy to reword. */
    const val HONESTY_LINE =
        "Kriyaba — an AI companion inspired by Mahavatar Babaji's teachings. " +
            "Guidance in his spirit, not the words of Babaji himself."
}

/** Why an answer came from the on-device library instead of the AI. */
enum class KriyabaOfflineReason {
    /** AI companion not consented (or revoked): library-only mode. */
    CONSENT_OFF,

    /** No route to the server (offline, timeout, DNS). */
    NETWORK,

    /** Server answered with an error, or a malformed reply. */
    SERVER,

    /** Server asked us to slow down (HTTP 429). */
    RATE_LIMITED
}

/** Outcome of one question to Kriyaba. */
sealed interface KriyabaResult {
    /** A reply composed by the server-side companion. */
    data class Online(
        val reply: String,
        /** True when the server's LLM routes were resting and it
         *  served a pre-written guidance instead. */
        val serverFallback: Boolean,
        /** Safety filter that produced this reply, if any. */
        val filter: String?
    ) : KriyabaResult

    /** Answered on-device from the bundled library, with citations. */
    data class Offline(val answer: KbAnswer, val reason: KriyabaOfflineReason) : KriyabaResult

    /** Consent has not been given; no network call was made. */
    data object ConsentRequired : KriyabaResult

    /** Today's free questions are used up; no network call was made. */
    data object CapReached : KriyabaResult
}

/**
 * Pure free-cap arithmetic (unit-tested): [FREE_DAILY_QUESTIONS]
 * server questions per local day for free practitioners; Premium
 * unlimited. Only questions that reach the server count — library
 * answers are free and uncounted, always.
 */
object KriyabaFreeCap {

    /** Questions remaining today; [Int.MAX_VALUE] for Premium. */
    fun remaining(storedDate: String, storedCount: Int, today: String, isPremium: Boolean): Int {
        if (isPremium) return Int.MAX_VALUE
        val used = if (storedDate == today) storedCount.coerceAtLeast(0) else 0
        return (KriyabaConfig.FREE_DAILY_QUESTIONS - used).coerceAtLeast(0)
    }

    fun canAsk(storedDate: String, storedCount: Int, today: String, isPremium: Boolean): Boolean =
        remaining(storedDate, storedCount, today, isPremium) > 0

    /** (date, count) after one counted question on [today]. */
    fun afterQuestion(storedDate: String, storedCount: Int, today: String): Pair<String, Int> =
        if (storedDate == today) today to (storedCount.coerceAtLeast(0) + 1) else today to 1
}

/**
 * HTTP transport seam: POSTs [jsonBody] to [path] and returns
 * (status code, response body). Throws on I/O failure. The seam
 * keeps the consent/cap/fallback logic unit-testable on the JVM.
 */
fun interface KriyabaTransport {
    fun post(path: String, jsonBody: String): Pair<Int, String>
}

/** Production transport: plain HttpURLConnection, no extra SDK. */
class HttpKriyabaTransport(
    private val baseUrl: String = KriyabaConfig.BASE_URL
) : KriyabaTransport {
    override fun post(path: String, jsonBody: String): Pair<Int, String> {
        val conn = URL(baseUrl + path).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 10_000
            // The server's LLM call can take most of a minute on a
            // slow free route; give it room before falling back.
            conn.readTimeout = 75_000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Accept", "application/json")
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(jsonBody) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
            return code to body
        } finally {
            conn.disconnect()
        }
    }
}

/** One parsed Server-Sent Event from /api/chat/stream. */
data class SseEvent(val event: String, val data: String)

/**
 * Pure SSE line parser (unit-tested): feed lines, get events.
 * Handles `event:` / `data:` fields, blank-line dispatch, comment
 * lines and multi-line data. Mirrors the backend's sentence stream
 * (event: sentence / event: done).
 */
class SseParser {
    private var eventName = "message"
    private val data = StringBuilder()

    /** Returns a completed event when [line] ends one, else null. */
    fun feed(line: String): SseEvent? {
        if (line.isEmpty()) {
            if (data.isEmpty()) { eventName = "message"; return null }
            val ev = SseEvent(eventName, data.toString())
            eventName = "message"
            data.setLength(0)
            return ev
        }
        if (line.startsWith(":")) return null // comment / keep-alive
        val colon = line.indexOf(':')
        val field = if (colon >= 0) line.substring(0, colon) else line
        var value = if (colon >= 0) line.substring(colon + 1) else ""
        if (value.startsWith(" ")) value = value.substring(1)
        when (field) {
            "event" -> eventName = value
            "data" -> {
                if (data.isNotEmpty()) data.append('\n')
                data.append(value)
            }
        }
        return null
    }
}

/**
 * Streaming transport seam: POSTs [jsonBody] to [path] and delivers
 * each parsed SSE event to [onEvent] as it arrives. Returns the
 * HTTP status code. Throws on I/O failure (before or during the
 * stream). Kept as a seam so retry/consent logic stays JVM-testable.
 */
fun interface KriyabaStreamTransport {
    fun postStream(path: String, jsonBody: String, onEvent: (SseEvent) -> Unit): Int
}

/** Production streaming transport: HttpURLConnection + SSE parsing. */
class HttpKriyabaStreamTransport(
    private val baseUrl: String = KriyabaConfig.BASE_URL
) : KriyabaStreamTransport {
    override fun postStream(path: String, jsonBody: String, onEvent: (SseEvent) -> Unit): Int {
        val conn = URL(baseUrl + path).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 10_000
            // Sentences arrive within seconds; the read timeout only
            // guards a stalled stream (server deadline is 30 s).
            conn.readTimeout = 45_000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Accept", "text/event-stream")
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(jsonBody) }
            val code = conn.responseCode
            if (code !in 200..299) return code
            val parser = SseParser()
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    parser.feed(line)?.let(onEvent)
                }
            }
            return code
        } finally {
            conn.disconnect()
        }
    }
}

/** Terminal outcome of a streamed question. */
sealed interface KriyabaStreamResult {
    /** Stream completed; [reply] is the joined sentences. */
    data class Online(
        val reply: String,
        val serverFallback: Boolean,
        val filter: String?,
        /** v0.8.1: true when the stream died after some sentences
         *  but before the done event — the UI offers Continue. */
        val partial: Boolean = false
    ) : KriyabaStreamResult

    /** No usable stream (after the one retry) — library answered. */
    data class Offline(val answer: KbAnswer, val reason: KriyabaOfflineReason) : KriyabaStreamResult

    data object ConsentRequired : KriyabaStreamResult
    data object CapReached : KriyabaStreamResult
}

/**
 * One conversation with Kriyaba. [sessionId] is per app session —
 * the server keeps a short in-memory context under it and persists
 * nothing.
 */
class KriyabaClient(
    private val transport: KriyabaTransport = HttpKriyabaTransport(),
    private val streamTransport: KriyabaStreamTransport = HttpKriyabaStreamTransport(),
    val sessionId: String = UUID.randomUUID().toString()
) {
    /**
     * Signed session token returned by the hardened backend
     * (v0.9.0): stored in memory only, sent on later chat/stream/
     * report calls to prove session ownership. Null until the
     * server issues one; legacy servers simply never set it and
     * nothing breaks.
     */
    @Volatile var sessionToken: String? = null
        private set

    private fun bodyWithSession(extra: JSONObject): String {
        sessionToken?.takeIf { it.isNotBlank() }?.let { extra.put("session_token", it) }
        return extra.toString()
    }

    private fun captureSessionToken(json: JSONObject) {
        json.optString("session_token").takeIf { it.isNotBlank() && it != "null" }
            ?.let { sessionToken = it }
    }


    /**
     * Asks [question]. Order of gates, each before any network use:
     * consent → free cap → server. Any server failure degrades to
     * a cited library answer via [AskKb].
     *
     * The caller records a counted question (Prefs) when the result
     * is [KriyabaResult.Online] — the only outcome that reached the
     * server.
     */
    suspend fun ask(
        question: String,
        consent: Boolean,
        storedDate: String,
        storedCount: Int,
        today: String,
        isPremium: Boolean,
        excerpts: List<KbExcerpt> = ContentPack.kbExcerpts()
    ): KriyabaResult {
        val q = question.trim()
        if (q.isEmpty()) return KriyabaResult.Offline(AskKb.answer(q, excerpts), KriyabaOfflineReason.NETWORK)
        if (!consent) return KriyabaResult.ConsentRequired
        if (!KriyabaFreeCap.canAsk(storedDate, storedCount, today, isPremium)) {
            return KriyabaResult.CapReached
        }
        val body = bodyWithSession(
            JSONObject().put("session_id", sessionId).put("message", q)
        )
        val (code, responseBody) = try {
            withContext(Dispatchers.IO) { transport.post("/api/chat", body) }
        } catch (e: Exception) {
            return KriyabaResult.Offline(AskKb.answer(q, excerpts), KriyabaOfflineReason.NETWORK)
        }
        return when {
            code == 429 ->
                KriyabaResult.Offline(AskKb.answer(q, excerpts), KriyabaOfflineReason.RATE_LIMITED)
            code !in 200..299 ->
                KriyabaResult.Offline(AskKb.answer(q, excerpts), KriyabaOfflineReason.SERVER)
            else -> parseChatReply(responseBody)
                ?: KriyabaResult.Offline(AskKb.answer(q, excerpts), KriyabaOfflineReason.SERVER)
        }
    }

    /**
     * Asks [question] over the real-time sentence stream (v0.7.0).
     * Same gates as [ask], in the same order, each before any
     * network use: consent → free cap → server. [onSentence] is
     * invoked on the IO dispatcher as each complete, safety-checked
     * sentence arrives, so the UI can speak sentence 1 while
     * sentence 3 is still generating.
     *
     * Retry rule: one automatic retry when the connection fails
     * before the first sentence (heals transients). Once a sentence
     * has been delivered the stream is never restarted — a failure
     * then completes the reply with the sentences already received,
     * so speech is never duplicated. The caller records a counted
     * question only for [KriyabaStreamResult.Online] (the server
     * composed a reply).
     */
    suspend fun askStreaming(
        question: String,
        consent: Boolean,
        storedDate: String,
        storedCount: Int,
        today: String,
        isPremium: Boolean,
        excerpts: List<KbExcerpt> = ContentPack.kbExcerpts(),
        onSentence: (String) -> Unit
    ): KriyabaStreamResult {
        val q = question.trim()
        if (q.isEmpty()) return KriyabaStreamResult.Offline(
            AskKb.answer(q, excerpts), KriyabaOfflineReason.NETWORK
        )
        if (!consent) return KriyabaStreamResult.ConsentRequired
        if (!KriyabaFreeCap.canAsk(storedDate, storedCount, today, isPremium)) {
            return KriyabaStreamResult.CapReached
        }
        val body = bodyWithSession(
            JSONObject().put("session_id", sessionId).put("message", q)
        )

        var attempt = 0
        while (true) {
            attempt += 1
            val sentences = mutableListOf<String>()
            var fallback = false
            var filter: String? = null
            var done = false
            val code = try {
                withContext(Dispatchers.IO) {
                    streamTransport.postStream("/api/chat/stream", body) { event ->
                        when (event.event) {
                            "sentence" -> {
                                val text = runCatching {
                                    JSONObject(event.data).optString("text").trim()
                                }.getOrDefault("")
                                if (text.isNotEmpty()) {
                                    sentences += text
                                    onSentence(text)
                                }
                            }
                            "done" -> {
                                done = true
                                runCatching {
                                    val json = JSONObject(event.data)
                                    captureSessionToken(json)
                                    fallback = json.optBoolean("fallback", false)
                                    filter = json.optString("filter")
                                        .takeIf { it.isNotBlank() && it != "null" }
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                -1
            }
            when {
                sentences.isNotEmpty() -> return KriyabaStreamResult.Online(
                    reply = sentences.joinToString(" "),
                    serverFallback = fallback,
                    filter = filter,
                    partial = !done
                )
                code == 429 -> return KriyabaStreamResult.Offline(
                    AskKb.answer(q, excerpts), KriyabaOfflineReason.RATE_LIMITED
                )
                attempt < 2 -> continue // one retry heals transients
                code in 200..299 && done -> return KriyabaStreamResult.Offline(
                    AskKb.answer(q, excerpts), KriyabaOfflineReason.SERVER
                )
                code in 200..299 || code > 0 -> return KriyabaStreamResult.Offline(
                    AskKb.answer(q, excerpts), KriyabaOfflineReason.SERVER
                )
                else -> return KriyabaStreamResult.Offline(
                    AskKb.answer(q, excerpts), KriyabaOfflineReason.NETWORK
                )
            }
        }
    }

    /** Library-only answer (consent off, cap reached, or user choice). */
    fun askLibrary(question: String, excerpts: List<KbExcerpt> = ContentPack.kbExcerpts()): KbAnswer =
        AskKb.answer(question.trim(), excerpts)

    /** Parses the server's chat reply; null when malformed/empty. */
    fun parseChatReply(responseBody: String): KriyabaResult.Online? = runCatching {
        val json = JSONObject(responseBody)
        captureSessionToken(json)
        val reply = json.optString("reply").trim()
        if (reply.isEmpty()) return@runCatching null
        KriyabaResult.Online(
            reply = reply,
            serverFallback = json.optBoolean("fallback", false),
            filter = json.optString("filter").takeIf { it.isNotBlank() && it != "null" }
        )
    }.getOrNull()

    /** JSON body for a reply report (Play AI policy). No identity. */
    fun reportPayload(replyText: String, reason: String, note: String): String =
        bodyWithSession(
            JSONObject()
                .put("reply_text", replyText.trim().take(4000))
                .put("reason", reason.trim().take(64))
                .put("note", note.trim().take(1000))
                .put("session_id", sessionId)
        )

    /** Sends a reply report; true when the server stored it. */
    suspend fun report(replyText: String, reason: String, note: String): Boolean {
        val (code, _) = try {
            withContext(Dispatchers.IO) { transport.post("/api/report", reportPayload(replyText, reason, note)) }
        } catch (e: Exception) {
            return false
        }
        return code in 200..299
    }
}
