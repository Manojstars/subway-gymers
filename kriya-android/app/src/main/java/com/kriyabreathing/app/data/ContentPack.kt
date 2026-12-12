package com.kriyabreathing.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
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

/** Outcome of a content refresh attempt. */
sealed interface RefreshResult {
    data class Updated(val packVersion: String) : RefreshResult
    data object AlreadyCurrent : RefreshResult
    data class Failed(val reason: String) : RefreshResult
}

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
 * Updates: [refresh] fetches a newer manifest from
 * [COTAX_CONTENT_BASE_URL], downloads changed files into
 * filesDir/content-cache/<version>/, validates hashes, and only then
 * makes the new version active. Failures leave the current content
 * untouched.
 *
 * Transport note: the cotax channel must terminate TLS at Caddy so
 * TLS 1.3 negotiates the post-quantum hybrid X25519MLKEM768 by
 * default (standing PQC rule); never serve content over plain HTTP.
 */
object ContentPack {

    /**
     * PLACEHOLDER — replace with the real cotax content URL before
     * enabling refresh in production (https, Caddy-terminated for
     * PQC hybrid TLS). Until then refresh fails gracefully and the
     * bundled pack is used.
     */
    const val COTAX_CONTENT_BASE_URL = "https://cotax-content.example.com/kriya"

    const val BUNDLED_PACK_VERSION = "2.0.0"

    private const val ASSET_DIR = "content"
    private const val CACHE_DIR = "content-cache"
    private const val ACTIVE_FILE = "active-version.txt"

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

    private fun activeVersion(context: Context): String {
        val f = File(File(context.filesDir, CACHE_DIR), ACTIVE_FILE)
        return runCatching { f.readText().trim() }.getOrNull()
            ?.takeIf { it.isNotBlank() } ?: BUNDLED_PACK_VERSION
    }

    private fun readPackFile(context: Context, name: String): String? {
        // Cached (downloaded) version first, bundled assets as fallback.
        val version = activeVersion(context)
        if (version != BUNDLED_PACK_VERSION) {
            val cached = File(File(File(context.filesDir, CACHE_DIR), version), name)
            runCatching { cached.readText() }.getOrNull()?.let { return it }
        }
        return runCatching {
            context.assets.open("$ASSET_DIR/$name").bufferedReader().use { it.readText() }
        }.getOrNull()
    }

    /**
     * Loads and validates the active pack. Call once at startup (off
     * the main thread is fine; it only reads small files). Safe to
     * call repeatedly. Returns the active manifest, or null when the
     * pack is unusable — every getter then serves bundled Kotlin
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

    // ------------------------------------------------------------ refresh

    /**
     * Downloads a newer pack from [COTAX_CONTENT_BASE_URL] when one
     * exists. All-or-nothing: files are hash-validated in a staging
     * directory and the active version flips only on full success.
     * Network or validation failure leaves current content untouched.
     */
    suspend fun refresh(context: Context): RefreshResult = withContext(Dispatchers.IO) {
        runCatching {
            val remoteManifestJson = fetch("$COTAX_CONTENT_BASE_URL/manifest.json")
                ?: return@withContext RefreshResult.Failed("manifest unreachable")
            val remote = parseManifest(remoteManifestJson)
                ?: return@withContext RefreshResult.Failed("manifest malformed")
            if (compareVersions(remote.packVersion, activePackVersion()) <= 0) {
                return@withContext RefreshResult.AlreadyCurrent
            }
            val cacheRoot = File(context.filesDir, CACHE_DIR)
            val staging = File(cacheRoot, "staging-${remote.packVersion}")
            staging.deleteRecursively()
            staging.mkdirs()
            for (file in remote.files) {
                val bytes = fetchBytes("$COTAX_CONTENT_BASE_URL/${file.name}")
                    ?: return@withContext RefreshResult.Failed("download failed: ${file.name}")
                if (!validate(file, bytes)) {
                    return@withContext RefreshResult.Failed("hash mismatch: ${file.name}")
                }
                File(staging, file.name).writeBytes(bytes)
            }
            File(staging, "manifest.json").writeText(remoteManifestJson)
            val target = File(cacheRoot, remote.packVersion)
            target.deleteRecursively()
            if (!staging.renameTo(target)) {
                return@withContext RefreshResult.Failed("cache activation failed")
            }
            File(cacheRoot, ACTIVE_FILE).writeText(remote.packVersion)
            load(context)
            RefreshResult.Updated(remote.packVersion)
        }.getOrElse { RefreshResult.Failed(it.message ?: "refresh failed") }
    }

    private fun fetch(url: String): String? = fetchBytes(url)?.toString(Charsets.UTF_8)

    private fun fetchBytes(url: String): ByteArray? {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 20_000
            requestMethod = "GET"
        }
        return try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK) null
            else conn.inputStream.use { it.readBytes() }
        } catch (e: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }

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
                scalingNote = t.optString("scaling", "")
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
