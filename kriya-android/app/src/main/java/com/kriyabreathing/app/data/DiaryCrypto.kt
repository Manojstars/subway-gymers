package com.kriyabreathing.app.data

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Diary encryption (v0.2.0 trust layer). The spiritual diary is
 * encrypted at rest with AES-256-GCM. On device the key lives in the
 * Android Keystore and never leaves it; this file is the pure-JVM
 * cipher core so the round-trip is unit-testable without Android.
 *
 * Wire format: IV (12 bytes, random per write) || GCM ciphertext+tag.
 */
interface DiaryCrypto {
    fun encrypt(plain: ByteArray): ByteArray
    fun decrypt(data: ByteArray): ByteArray
}

class AesGcmDiaryCrypto(private val keyProvider: () -> SecretKey) : DiaryCrypto {

    private val random = SecureRandom()

    override fun encrypt(plain: ByteArray): ByteArray {
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, keyProvider(), GCMParameterSpec(TAG_BITS, iv))
        return iv + cipher.doFinal(plain)
    }

    override fun decrypt(data: ByteArray): ByteArray {
        require(data.size > IV_BYTES) { "ciphertext too short" }
        val iv = data.copyOfRange(0, IV_BYTES)
        val body = data.copyOfRange(IV_BYTES, data.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, keyProvider(), GCMParameterSpec(TAG_BITS, iv))
        return cipher.doFinal(body)
    }

    companion object {
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
    }
}

/**
 * Minimal, dependency-free JSON codec for diary entries. Written by
 * hand (instead of org.json) so the diary path is fully JVM-testable
 * and carries no reflection for R8 to trip over. Format matches the
 * legacy DataStore JSON exactly: [{"at":..,"name":..,"seconds":..,"note":..}]
 */
object DiaryJson {

    fun encode(entries: List<DiaryEntry>): String {
        val sb = StringBuilder("[")
        entries.forEachIndexed { i, e ->
            if (i > 0) sb.append(',')
            sb.append('{')
            sb.append("\"at\":").append(e.atMillis)
            sb.append(",\"name\":").append(quote(e.practiceName))
            sb.append(",\"seconds\":").append(e.seconds)
            sb.append(",\"note\":").append(quote(e.note))
            sb.append('}')
        }
        return sb.append(']').toString()
    }

    fun decode(raw: String): List<DiaryEntry> {
        if (raw.isBlank()) return emptyList()
        return runCatching { Parser(raw).parseEntries() }.getOrDefault(emptyList())
    }

    private fun quote(s: String): String {
        val sb = StringBuilder("\"")
        for (c in s) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> if (c.code < 0x20) {
                    sb.append(String.format("\\u%04x", c.code))
                } else {
                    sb.append(c)
                }
            }
        }
        return sb.append('"').toString()
    }

    /** Small tolerant parser for the flat diary array shape. */
    private class Parser(private val s: String) {
        private var i = 0

        fun parseEntries(): List<DiaryEntry> {
            val out = mutableListOf<DiaryEntry>()
            skipWs()
            expect('[')
            skipWs()
            if (peek() == ']') return out
            while (true) {
                out += parseEntry()
                skipWs()
                if (peek() == ',') { i++; continue }
                expect(']')
                return out
            }
        }

        private fun parseEntry(): DiaryEntry {
            skipWs(); expect('{')
            var at = 0L; var name = ""; var seconds = 0; var note = ""
            while (true) {
                skipWs()
                if (peek() == '}') { i++; break }
                val key = parseString()
                skipWs(); expect(':'); skipWs()
                when (key) {
                    "at" -> at = parseNumber().toLong()
                    "seconds" -> seconds = parseNumber().toInt()
                    "name" -> name = parseString()
                    "note" -> note = parseString()
                    else -> skipValue()
                }
                skipWs()
                if (peek() == ',') { i++; continue }
                expect('}')
                break
            }
            return DiaryEntry(at, name, seconds, note)
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (i < s.length) {
                val c = s[i++]
                when {
                    c == '"' -> return sb.toString()
                    c == '\\' && i < s.length -> when (val e = s[i++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'u' -> {
                            val hex = s.substring(i, minOf(i + 4, s.length))
                            sb.append(hex.toInt(16).toChar())
                            i += hex.length
                        }
                        else -> sb.append(e)
                    }
                    else -> sb.append(c)
                }
            }
            return sb.toString()
        }

        private fun parseNumber(): Double {
            val start = i
            while (i < s.length && (s[i].isDigit() || s[i] in "-+.eE")) i++
            return s.substring(start, i).toDouble()
        }

        private fun skipValue() {
            skipWs()
            when (peek()) {
                '"' -> parseString()
                '{', '[' -> {
                    var depth = 0
                    while (i < s.length) {
                        val c = s[i++]
                        if (c == '{' || c == '[') depth++
                        if (c == '}' || c == ']') { depth--; if (depth == 0) return }
                    }
                }
                else -> while (i < s.length && s[i] !in ",}]") i++
            }
        }

        private fun peek(): Char = if (i < s.length) s[i] else ' '
        private fun skipWs() { while (i < s.length && s[i].isWhitespace()) i++ }
        private fun expect(c: Char) {
            skipWs()
            require(i < s.length && s[i] == c) { "expected $c at $i" }
            i++
        }
    }
}
