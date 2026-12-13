package com.kriyabreathing.app.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.kriyabreathing.app.R
import java.io.File
import java.io.FileOutputStream

/**
 * Darshan share cards (J2#5, WhatsApp-first): a rendered blessing card —
 * medallion art, today's word, app name — shared through the system
 * share sheet. Requires the FileProvider manifest entry documented in
 * UI-INTEGRATION-NOTES-V020.md; falls back to text-only sharing if the
 * provider is not yet registered (never crashes).
 */
object ShareCards {
    /**
     * Share link: the live Kriya Breathing web app. Swap to the Play
     * listing URL (play.google.com/store/apps/details?id=
     * com.kriyabreathing.app) in the first post-launch update.
     */
    const val APP_LINK = "https://manojstars.github.io/subway-gymers/kriya-breathing/"
    const val FILE_PROVIDER_AUTHORITY = "com.kriyabreathing.app.fileprovider"

    fun shareBlessing(context: Context, blessing: String, practiceName: String? = null) {
        val text = buildString {
            append(blessing)
            append("\n\n— Kriya Breathing")
            if (practiceName != null) append(" · $practiceName")
            append("\n$APP_LINK")
        }
        val bitmap = runCatching { renderCard(context, blessing) }.getOrNull()
        val uri = bitmap?.let { bmp ->
            runCatching {
                val dir = File(context.cacheDir, "share-cards").apply { mkdirs() }
                val file = File(dir, "darshan-${System.currentTimeMillis()}.png")
                FileOutputStream(file).use { out -> bmp.compress(Bitmap.CompressFormat.PNG, 100, out) }
                FileProvider.getUriForFile(context, FILE_PROVIDER_AUTHORITY, file)
            }.getOrNull()
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            if (uri != null) {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } else {
                type = "text/plain"
            }
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, "A blessing from Kriya Breathing")
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share this blessing"))
        }
        UiPrefs.bumpCounter(context, "shares")
    }

    private fun renderCard(context: Context, blessing: String): Bitmap {
        val w = 1080; val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        // Dark Temple ground with a gold bloom.
        canvas.drawColor(android.graphics.Color.rgb(23, 17, 11))
        val bloom = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.RadialGradient(
                w / 2f, 430f, 520f,
                intArrayOf(android.graphics.Color.argb(140, 232, 185, 62), android.graphics.Color.TRANSPARENT),
                null, android.graphics.Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(w / 2f, 430f, 520f, bloom)
        // Medallion, circular with a gold ring.
        val art = BitmapFactory.decodeResource(context.resources, R.drawable.art_front)
        if (art != null) {
            val r = 300f
            val dst = RectF(w / 2f - r, 430f - r, w / 2f + r, 430f + r)
            canvas.save()
            val clip = android.graphics.Path().apply { addCircle(w / 2f, 430f, r, android.graphics.Path.Direction.CW) }
            canvas.clipPath(clip)
            canvas.drawBitmap(art, null, dst, Paint(Paint.ANTI_ALIAS_FLAG))
            canvas.restore()
            // v0.4.0 artwork carries its own engraved ring at 0.485 of
            // the square; draw on that radius so the two read as one.
            val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = 6f
                color = android.graphics.Color.rgb(240, 192, 74)
            }
            canvas.drawCircle(w / 2f, 430f, r * 0.97f, ring)
        }
        // Blessing text, wrapped.
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(243, 234, 210)
            textSize = 46f; typeface = Typeface.SERIF; textAlign = Paint.Align.CENTER
        }
        val lines = wrap(blessing, textPaint, w - 180f).take(7)
        var y = 860f
        lines.forEach { line -> canvas.drawText(line, w / 2f, y, textPaint); y += 62f }
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(240, 192, 74)
            textSize = 40f; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("KRIYA BREATHING", w / 2f, h - 110f, namePaint)
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(194, 178, 153)
            textSize = 30f; textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Babaji breathes with you", w / 2f, h - 58f, subPaint)
        return bmp
    }

    private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
        val lines = mutableListOf<String>()
        var current = ""
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) current = candidate
            else { if (current.isNotEmpty()) lines += current; current = word }
        }
        if (current.isNotEmpty()) lines += current
        return lines
    }
}
