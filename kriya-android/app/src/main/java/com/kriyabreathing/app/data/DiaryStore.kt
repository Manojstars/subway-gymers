package com.kriyabreathing.app.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/**
 * Encrypted on-device diary store (v0.2.0). Entries live in a single
 * AES-GCM-encrypted file inside the app's no-backup directory, so the
 * diary is excluded from cloud backup and device transfer twice over
 * (noBackupFilesDir + dataExtractionRules). Pure JVM (File + crypto
 * interface) so it is unit-testable; Android wiring lives in
 * [AndroidDiaryStore].
 *
 * Migration: the v0.1.0 diary was a plaintext JSON string in
 * DataStore. [migrateLegacy] imports it once, writes the encrypted
 * file, and reports success so the caller can erase the legacy key.
 */
class DiaryStore(
    private val file: File,
    private val crypto: DiaryCrypto
) {
    private val _entries = MutableStateFlow<List<DiaryEntry>>(emptyList())
    val entries: StateFlow<List<DiaryEntry>> = _entries.asStateFlow()

    @Volatile private var loaded = false

    @Synchronized
    fun load() {
        if (loaded) return
        loaded = true
        _entries.value = readFromDisk()
    }

    @Synchronized
    fun add(entry: DiaryEntry) {
        load()
        val updated = (listOf(entry) + _entries.value).take(MAX_ENTRIES)
        writeToDisk(updated)
        _entries.value = updated
    }

    @Synchronized
    fun delete(atMillis: Long) {
        load()
        val updated = _entries.value.filterNot { it.atMillis == atMillis }
        writeToDisk(updated)
        _entries.value = updated
    }

    /** Erases every diary entry (Settings / Diary "Delete all"). */
    @Synchronized
    fun deleteAll() {
        load()
        writeToDisk(emptyList())
        _entries.value = emptyList()
    }

    /**
     * One-time import of the legacy plaintext diary JSON. Returns true
     * when the legacy value was consumed (imported or already migrated)
     * and the caller should erase it. Existing encrypted entries are
     * never overwritten by a stale legacy copy.
     */
    @Synchronized
    fun migrateLegacy(legacyJson: String?): Boolean {
        load()
        if (legacyJson.isNullOrBlank()) return true
        if (file.exists() && _entries.value.isNotEmpty()) return true
        val imported = DiaryJson.decode(legacyJson)
        if (imported.isNotEmpty()) {
            writeToDisk(imported.take(MAX_ENTRIES))
            _entries.value = imported.take(MAX_ENTRIES)
        }
        return true
    }

    private fun readFromDisk(): List<DiaryEntry> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val plain = crypto.decrypt(file.readBytes())
            DiaryJson.decode(String(plain, Charsets.UTF_8))
        }.getOrDefault(emptyList())
    }

    private fun writeToDisk(entries: List<DiaryEntry>) {
        val plain = DiaryJson.encode(entries).toByteArray(Charsets.UTF_8)
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeBytes(crypto.encrypt(plain))
        if (!tmp.renameTo(file)) {
            file.writeBytes(tmp.readBytes())
            tmp.delete()
        }
    }

    companion object {
        const val MAX_ENTRIES = 200
        const val FILE_NAME = "diary.enc"
    }
}
