package com.kriyabreathing.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.json.JSONObject
import java.io.File
import javax.crypto.KeyGenerator

class DiaryExportTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val entries = listOf(
        DiaryEntry(1_700_000_100_000L, "Hong-Sau", 600, "The breath was quiet."),
        DiaryEntry(1_700_000_000_000L, "Sit in Silence", 1200, "First line.\nSecond line.")
    )

    @Test
    fun textExportIsOldestFirstAndComplete() {
        val text = DiaryExport.toText(entries)
        assertTrue(text.contains("my diary"))
        assertTrue(text.indexOf("Sit in Silence") < text.indexOf("Hong-Sau"))
        assertTrue(text.contains("The breath was quiet."))
        assertTrue(text.contains("10 min"))
        assertTrue(text.contains("20 min"))
    }

    @Test
    fun textExportEmptyState() {
        assertTrue(DiaryExport.toText(emptyList()).contains("no entries"))
    }

    @Test
    fun jsonExportRoundTrips() {
        val root = JSONObject(DiaryExport.toJson(entries))
        assertEquals("Kriya Breathing", root.getString("app"))
        val arr = root.getJSONArray("entries")
        assertEquals(2, arr.length())
        // Oldest first.
        assertEquals("Sit in Silence", arr.getJSONObject(0).getString("practiceName"))
        assertEquals(600, arr.getJSONObject(1).getInt("seconds"))
        assertEquals("The breath was quiet.", arr.getJSONObject(1).getString("note"))
    }

    @Test
    fun deleteAllErasesEverything() {
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        val store = DiaryStore(File(temp.root, "diary.enc"), AesGcmDiaryCrypto { key })
        entries.forEach { store.add(it) }
        assertEquals(2, store.entries.value.size)
        store.deleteAll()
        assertTrue(store.entries.value.isEmpty())
        // A fresh store over the same file also sees nothing.
        val reopened = DiaryStore(File(temp.root, "diary.enc"), AesGcmDiaryCrypto { key })
        reopened.load()
        assertTrue(reopened.entries.value.isEmpty())
    }
}
