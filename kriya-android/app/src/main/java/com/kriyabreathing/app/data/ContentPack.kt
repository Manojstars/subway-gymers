package com.kriyabreathing.app.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/** Content language for Listen scripts, quotes and session cues. */
enum class ContentLanguage(val code: String) {
    EN("en"), HI("hi");

    companion object {
        fun fromCode(code: String?): ContentLanguage =
            entries.firstOrNull { it.code == code?.lowercase() } ?: EN
    }
}

/** One file entry of the content-pack manifest. */
data class PackFile(val name: String, val sha256: String, val bytes: Long)

/** Versioned content-pack manifest (assets/content/manifest.json). */
data class PackManifest(val packVersion: String, val generatedAt: String, val files: List<PackFile>)

/**
 * Versioned content packs (v0.2.0 Curriculum Engine).
 *
 * Content ships as JSON under assets/content/ (manifest + learn,
 * techniques, talks, quotes, calendar, kb, voice-cues), generated
 * from the same source as the bundled Kotlin content. The loader
 * validates every file's SHA-256 against the manifest; any mismatch
 * or parse failure falls back to the bundled Kotlin content, so the
 * app is fully functional offline with no pack at all.
 *
 * There is deliberately NO network refresh: a hash check against an
 * unsigned manifest proves consistency, not authenticity. Content
 * updates ship with app updates until a signed-manifest channel
 * (Ed25519-verified, Caddy-terminated PQC TLS) is built and reviewed.
 * The app therefore needs no INTERNET permission for content.
 */
object ContentPack {

    const val BUNDLED_PACK_VERSION = "2.0.0"

    private const val ASSET_DIR = "content"

    /**
     * Bumped when an async load finishes so Compose readers of the
     * pack getters recompose with pack content. Until then getters
     * serve the bundled Kotlin content (identical at this version).
     */
    private val _loadGeneration = MutableStateFlow(0)
    val loadGeneration: StateFlow<Int> = _loadGeneration.asStateFlow()

    @Volatile private var loadedManifest: PackManifest? = null
    @Volatile private var cachedStages: List<LearnStage>? = null
    @Volatile private var cachedTechniques: List<Technique>? = null
    @Volatile private var cachedTalks: List<Talk>? = null
    @Volatile private var cachedQuotes: List<Quote>? = null
    @Volatile private var cachedKb: List<KbExcerpt>? = null

    // ------------------------------------------------------------ manifest

    /** Parses manifest JSON; null on any malformation. */
    fun parseManifest(json: String): PackManifest? = runCatching {
        val root = JSONObject(json)
        val filesJson = root.getJSONArray("files")
        val files = (0 until filesJson.length()).map { i ->
            val f = filesJson.getJSONObject(i)
            PackFile(f.getString("name"), f.getString("sha256"), f.optLong("bytes", 0L))
        }
        PackManifest(root.getString("packVersion"), root.optString("generatedAt", ""), files)
    }.getOrNull()

    /** SHA-256 hex of [bytes]. */
    fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }

    /** True when [bytes] match the manifest entry's hash. */
    fun validate(file: PackFile, bytes: ByteArray): Boolean =
        sha256Hex(bytes).equals(file.sha256, ignoreCase = true)

    /** Compares dotted numeric versions: positive when [a] > [b]. */
    fun compareVersions(a: String, b: String): Int {
        val pa = a.split(".").map { it.toIntOrNull() ?: 0 }
        val pb = b.split(".").map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val d = (pa.getOrElse(i) { 0 }) - (pb.getOrElse(i) { 0 })
            if (d != 0) return d
        }
        return 0
    }

    // ------------------------------------------------------------ loading

    private fun readPackFile(context: Context, name: String): String? =
        runCatching {
            context.assets.open("$ASSET_DIR/$name").bufferedReader().use { it.readText() }
        }.getOrNull()

    /**
     * Loads and validates the bundled pack on [Dispatchers.IO] and
     * bumps [loadGeneration] when done. Call once at startup; safe to
     * call repeatedly. UI reads before completion serve the bundled
     * Kotlin fallback, so first frame never waits on disk.
     */
    fun loadAsync(context: Context, scope: CoroutineScope) {
        scope.launch {
            withContext(Dispatchers.IO) { load(context.applicationContext) }
            _loadGeneration.value += 1
        }
    }

    /**
     * Synchronous load (IO dispatcher or tests only — never call on
     * the main thread). Returns the active manifest, or null when the
     * pack is unusable; every getter then serves bundled Kotlin
     * content.
     */
    fun load(context: Context): PackManifest? {
        val manifestJson = readPackFile(context, "manifest.json") ?: return null
        val manifest = parseManifest(manifestJson) ?: return null
        // Validate every file before trusting any of them.
        for (file in manifest.files) {
            val bytes = readPackFile(context, file.name)?.toByteArray(Charsets.UTF_8)
                ?: return null
            if (!validate(file, bytes)) return null
        }
        loadedManifest = manifest
        cachedStages = readPackFile(context, "learn.json")?.let { parseLearn(it) }
        cachedTechniques = readPackFile(context, "techniques.json")?.let { parseTechniques(it) }
        cachedTalks = readPackFile(context, "talks.json")?.let { parseTalks(it) }
        cachedQuotes = readPackFile(context, "quotes.json")?.let { parseQuotes(it) }
        cachedKb = readPackFile(context, "kb.json")?.let { parseKb(it) }
        return manifest
    }

    /** Active pack version, or the bundled version before [load]. */
    fun activePackVersion(): String = loadedManifest?.packVersion ?: BUNDLED_PACK_VERSION

    // ------------------------------------------------------------ getters
    // Pack-first with bundled-Kotlin fallback; UI may use either this
    // object or the Kotlin objects directly — they carry the same
    // content at the bundled version.

    fun stages(): List<LearnStage> = cachedStages ?: LearnContent.stages
    fun lessonsByStage(stageId: String): List<Lesson> =
        stages().firstOrNull { it.id == stageId }?.lessons ?: emptyList()
    fun lessonById(id: String): Lesson? =
        stages().asSequence().flatMap { it.lessons }.firstOrNull { it.id == id }

    fun techniques(): List<Technique> = cachedTechniques ?: Techniques.guided
    fun techniqueById(id: String): Technique? =
        techniques().firstOrNull { it.id == id }
            ?: runCatching { Techniques.byIdOrSilence(id) }.getOrNull()

    fun talks(): List<Talk> = cachedTalks ?: Talks.all
    fun talkById(id: String): Talk? = talks().firstOrNull { it.id == id }

    fun quotes(): List<Quote> = cachedQuotes ?: Quotes.bank
    fun quoteForDate(date: java.time.LocalDate): Quote =
        quotes().let { it[date.dayOfYear % it.size] }

    fun kbExcerpts(): List<KbExcerpt> = cachedKb ?: emptyList()

    // ------------------------------------------------------------ parsing

    private fun JSONArray.strings(): List<String> =
        (0 until length()).map { optString(it, "") }

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (isNull(key)) null else optString(key, "").ifBlank { null }

    private fun parseLearn(json: String): List<LearnStage>? = runCatching {
        val stagesJson = JSONObject(json).getJSONArray("stages")
        (0 until stagesJson.length()).map { si ->
            val s = stagesJson.getJSONObject(si)
            val lessonsJson = s.getJSONArray("lessons")
            val lessons = (0 until lessonsJson.length()).map { li ->
                val l = lessonsJson.getJSONObject(li)
                Lesson(
                    id = l.getString("id"),
                    title = l.getString("title"),
                    minutes = l.optInt("minutes", 7),
                    read = l.optString("read", ""),
                    practiseTechniqueId = l.optStringOrNull("practiseTechniqueId"),
                    practiseNote = l.optString("practiseNote", ""),
                    reflectPrompt = l.optString("reflectPrompt", l.optString("reflect", "")),
                    talkId = l.optStringOrNull("talkId"),
                    listenText = l.optString("listen", ""),
                    listenTextHi = l.optString("listenHi", ""),
                    citations = l.optJSONArray("citations")?.strings() ?: emptyList(),
                    accessTag = l.optString("accessTag", "PUBLIC-DETAILED"),
                    closedDoor = l.optBoolean("closedDoor", false)
                )
            }
            val premium = s.optBoolean("premium", false)
            LearnStage(
                id = s.getString("id"),
                title = s.getString("title"),
                subtitle = s.optString("subtitle", ""),
                premium = premium,
                lessons = lessons,
                lockedTitles = if (premium) lessons.map { it.title } else emptyList()
            )
        }
    }.getOrNull()

    private fun parseTechniques(json: String): List<Technique>? = runCatching {
        val arr = JSONObject(json).getJSONArray("techniques")
        (0 until arr.length()).mapNotNull { i ->
            val t = arr.getJSONObject(i)
            val id = t.getString("id")
            if (id == "silence" || id == "long_deep") return@mapNotNull null
            Technique(
                id = id,
                name = t.getString("name"),
                section = runCatching { Section.valueOf(t.getString("section")) }
                    .getOrDefault(Section.KUNDALINI),
                difficulty = t.optString("difficulty", "Beginner"),
                tagline = t.optString("tagline", ""),
                pattern = t.optString("pattern", ""),
                artwork = runCatching { Artwork.valueOf(t.getString("artwork")) }
                    .getOrDefault(Artwork.FRONT),
                instrument = runCatching { Instrument.valueOf(t.getString("instrument")) }
                    .getOrDefault(Instrument.NONE),
                cautionGated = t.optBoolean("cautionGated", false),
                defaultMinutes = t.optInt("defaultMinutes", 3),
                minuteOptions = t.optJSONArray("minuteOptions")
                    ?.let { a -> (0 until a.length()).map { a.optInt(it, 3) } }
                    ?: listOf(3),
                paleBackground = t.optBoolean("paleBackground", false),
                accessTag = t.optString("accessTag", "PUBLIC-DETAILED"),
                kbSource = t.optString("kbSource", ""),
                citations = t.optJSONArray("citations")?.strings() ?: emptyList(),
                postureNotes = t.optJSONArray("posture")?.strings() ?: emptyList(),
                scalingNote = t.optString("scaling", ""),
                lineage = t.optString("lineage", ""),
                evidenceTier = t.optString("evidenceTier", "")
            )
        }
    }.getOrNull()

    private fun parseTalks(json: String): List<Talk>? = runCatching {
        val arr = JSONObject(json).getJSONArray("talks")
        (0 until arr.length()).map { i ->
            val t = arr.getJSONObject(i)
            Talk(
                id = t.getString("id"),
                title = t.getString("title"),
                minutes = t.optInt("minutes", 9),
                series = t.optString("series", "Foundations"),
                paragraphs = t.optJSONArray("paragraphs")?.strings() ?: emptyList(),
                citations = t.optJSONArray("citations")?.strings() ?: emptyList(),
                practiseTechniqueId = t.optStringOrNull("practiseTechniqueId"),
                audioStatus = t.optString("audioStatus", "tts")
            )
        }
    }.getOrNull()

    private fun parseQuotes(json: String): List<Quote>? = runCatching {
        val arr = JSONObject(json).getJSONArray("quotes")
        (0 until arr.length()).map { i ->
            val q = arr.getJSONObject(i)
            Quote(
                text = q.getString("text"),
                category = q.optString("category", "Peace"),
                textHi = q.optString("textHi", "")
            )
        }
    }.getOrNull()

    private fun parseKb(json: String): List<KbExcerpt>? = runCatching {
        val arr = JSONObject(json).getJSONArray("excerpts")
        (0 until arr.length()).map { i ->
            val e = arr.getJSONObject(i)
            KbExcerpt(
                id = e.getString("id"),
                title = e.getString("title"),
                kbPath = e.getString("kbPath"),
                accessTag = e.optString("accessTag", "PUBLIC-DESCRIBED"),
                excerpt = e.optString("excerpt", ""),
                keywords = e.optJSONArray("keywords")?.strings() ?: emptyList()
            )
        }
    }.getOrNull()
}
