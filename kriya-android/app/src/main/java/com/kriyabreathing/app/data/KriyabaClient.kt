package com.kriyabreathing.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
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

/**
 * One conversation with Kriyaba. [sessionId] is per app session —
 * the server keeps a short in-memory context under it and persists
 * nothing.
 */
class KriyabaClient(
    private val transport: KriyabaTransport = HttpKriyabaTransport(),
    val sessionId: String = UUID.randomUUID().toString()
) {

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
        val body = JSONObject()
            .put("session_id", sessionId)
            .put("message", q)
            .toString()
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

    /** Library-only answer (consent off, cap reached, or user choice). */
    fun askLibrary(question: String, excerpts: List<KbExcerpt> = ContentPack.kbExcerpts()): KbAnswer =
        AskKb.answer(question.trim(), excerpts)

    /** Parses the server's chat reply; null when malformed/empty. */
    fun parseChatReply(responseBody: String): KriyabaResult.Online? = runCatching {
        val json = JSONObject(responseBody)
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
        JSONObject()
            .put("reply_text", replyText.trim().take(4000))
            .put("reason", reason.trim().take(64))
            .put("note", note.trim().take(1000))
            .put("session_id", sessionId)
            .toString()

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
