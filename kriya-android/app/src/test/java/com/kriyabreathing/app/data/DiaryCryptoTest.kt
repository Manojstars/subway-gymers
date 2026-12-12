package com.kriyabreathing.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import javax.crypto.KeyGenerator

class DiaryCryptoTest {

    @get:Rule
    val temp = TemporaryFolder()

    private fun crypto(): AesGcmDiaryCrypto {
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        return AesGcmDiaryCrypto { key }
    }

    @Test
    fun encryptDecryptRoundTrip() {
        val c = crypto()
        val plain = "Dear Babaji, today the breath was quiet. ॐ".toByteArray(Charsets.UTF_8)
        val cipher = c.encrypt(plain)
        assertFalse(cipher.contentEquals(plain))
        assertTrue(c.decrypt(cipher).contentEquals(plain))
    }

    @Test
    fun ivIsRandomPerWrite() {
        val c = crypto()
        val plain = "same text".toByteArray()
        assertFalse(c.encrypt(plain).contentEquals(c.encrypt(plain)))
    }

    @Test
    fun tamperedCiphertextFails() {
        val c = crypto()
        val cipher = c.encrypt("secret".toByteArray())
        cipher[cipher.size - 1] = (cipher[cipher.size - 1] + 1).toByte()
        try {
            c.decrypt(cipher)
            fail("tampered ciphertext must not decrypt")
        } catch (expected: Exception) {
            // GCM authentication failure — expected.
        }
    }

    @Test
    fun diaryJsonRoundTripWithEscapes() {
        val entries = listOf(
            DiaryEntry(1_700_000_000_000L, "Hong-Sau", 180, "Line one\nLine \"two\" \\ end"),
            DiaryEntry(1_700_000_100_000L, "Silence", 600, "ॐ शान्तिः — tab\there")
        )
        val decoded = DiaryJson.decode(DiaryJson.encode(entries))
        assertEquals(entries, decoded)
    }

    @Test
    fun diaryJsonDecodesLegacyOrgJsonShape() {
        // The exact shape v0.1.0 wrote via org.json.
        val legacy = """[{"at":1700000000000,"name":"Hong-Sau","seconds":180,"note":"quiet"}]"""
        val decoded = DiaryJson.decode(legacy)
        assertEquals(1, decoded.size)
        assertEquals("Hong-Sau", decoded[0].practiceName)
        assertEquals(180, decoded[0].seconds)
        assertEquals("quiet", decoded[0].note)
    }

    @Test
    fun storePersistsEncryptedAndMigrates() {
        val file = File(temp.root, DiaryStore.FILE_NAME)
        val store = DiaryStore(file, crypto())
        val legacy = """[{"at":1700000000000,"name":"Silence","seconds":600,"note":"migrated"}]"""
        assertTrue(store.migrateLegacy(legacy))
        assertEquals(1, store.entries.value.size)
        assertEquals("migrated", store.entries.value[0].note)

        // The file on disk must not contain the plaintext note.
        val onDisk = String(file.readBytes(), Charsets.ISO_8859_1)
        assertFalse(onDisk.contains("migrated"))

        store.add(DiaryEntry(1_700_000_200_000L, "Hong-Sau", 180, "new"))
        assertEquals(2, store.entries.value.size)
        assertEquals("new", store.entries.value[0].note)

        store.delete(1_700_000_200_000L)
        assertEquals(1, store.entries.value.size)

        // A stale legacy copy never overwrites encrypted entries.
        assertTrue(store.migrateLegacy(legacy))
        assertEquals(1, store.entries.value.size)
    }
}
