package com.kriyabreathing.app.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Diary export builders (GDPR Art. 20 / DPDP access right): the user
 * can take their reflections out of the app as plain text or JSON
 * through the Android share sheet. Pure functions — unit-tested.
 * Export happens only on the user's explicit tap; nothing is sent
 * anywhere by the app itself.
 */
object DiaryExport {

    private val stamp: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault())

    /** Human-readable export, oldest first. */
    fun toText(entries: List<DiaryEntry>): String {
        if (entries.isEmpty()) return "Kriya Breathing diary — no entries yet.\n"
        val sb = StringBuilder()
        sb.appendLine("Kriya Breathing — my diary")
        sb.appendLine("Exported from the app on this phone. These words are yours.")
        sb.appendLine()
        entries.sortedBy { it.atMillis }.forEach { e ->
            sb.appendLine("— ${stamp.format(Instant.ofEpochMilli(e.atMillis))} · ${e.practiceName}" +
                if (e.seconds > 0) " · ${e.seconds / 60} min" else "")
            if (e.note.isNotBlank()) sb.appendLine(e.note)
            sb.appendLine()
        }
        return sb.toString()
    }

    /** Machine-readable export (JSON array, oldest first). */
    fun toJson(entries: List<DiaryEntry>): String {
        val arr = JSONArray()
        entries.sortedBy { it.atMillis }.forEach { e ->
            val obj = JSONObject()
            obj.put("atMillis", e.atMillis)
            obj.put("at", Instant.ofEpochMilli(e.atMillis).toString())
            obj.put("practiceName", e.practiceName)
            obj.put("seconds", e.seconds)
            obj.put("note", e.note)
            arr.put(obj)
        }
        val root = JSONObject()
        root.put("app", "Kriya Breathing")
        root.put("exportVersion", 1)
        root.put("entries", arr)
        return root.toString(2)
    }
}
