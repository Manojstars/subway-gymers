package com.kriyabreathing.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentPackTest {

    @Test
    fun manifestParses() {
        val json = """
            {"packVersion":"2.0.0","generatedAt":"2026-12-12",
             "files":[{"name":"learn.json","sha256":"abc","bytes":10}]}
        """.trimIndent()
        val manifest = ContentPack.parseManifest(json)
        assertNotNull(manifest)
        assertEquals("2.0.0", manifest!!.packVersion)
        assertEquals(1, manifest.files.size)
    }

    @Test
    fun malformedManifestRejected() {
        assertNull(ContentPack.parseManifest("not json"))
        assertNull(ContentPack.parseManifest("{}"))
        assertNull(ContentPack.parseManifest("""{"packVersion":"1"}"""))
    }

    @Test
    fun hashValidation() {
        val bytes = "hello kriya".toByteArray(Charsets.UTF_8)
        val file = PackFile("x.json", ContentPack.sha256Hex(bytes), bytes.size.toLong())
        assertTrue(ContentPack.validate(file, bytes))
        assertFalse(ContentPack.validate(file, "tampered".toByteArray(Charsets.UTF_8)))
    }

    @Test
    fun versionComparison() {
        assertTrue(ContentPack.compareVersions("2.0.1", "2.0.0") > 0)
        assertTrue(ContentPack.compareVersions("2.0.0", "2.0.1") < 0)
        assertEquals(0, ContentPack.compareVersions("2.0.0", "2.0.0"))
        assertTrue(ContentPack.compareVersions("10.0", "2.0") > 0)
    }

    @Test
    fun gettersFallBackToBundledContentBeforeLoad() {
        // No load() has run in this process: getters must still serve
        // the bundled Kotlin content (the app is usable offline).
        assertTrue(ContentPack.stages().isNotEmpty())
        assertTrue(ContentPack.techniques().isNotEmpty())
        assertTrue(ContentPack.talks().isNotEmpty())
        assertTrue(ContentPack.quotes().isNotEmpty())
        assertEquals(ContentPack.BUNDLED_PACK_VERSION, ContentPack.activePackVersion())
    }
}
