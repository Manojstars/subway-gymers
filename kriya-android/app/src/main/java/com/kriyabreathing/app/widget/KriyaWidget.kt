package com.kriyabreathing.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.ContentScale
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.size
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontStyle
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.kriyabreathing.app.R
import com.kriyabreathing.app.data.Quotes
import com.kriyabreathing.app.data.SitTogether
import com.kriyabreathing.app.platform.DeepLinks

/**
 * Home-screen widget (v0.2.0): today's Kriyaba quote, a one-tap
 * "Sit now" (3-minute Hong-Sau), and the next Sit Together countdown.
 * Data comes from the existing Quotes/SitTogether APIs. Taps use the
 * [DeepLinks] extras contract.
 */
class KriyaWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val quote = Quotes.forToday()
        // v0.7.4: widget quote follows the chosen language mirror.
        val quoteText = quote.textFor(
            com.kriyabreathing.app.data.ContentLanguage.fromCode(
                com.kriyabreathing.app.ui.UiPrefs.languageCode(context)
            )
        )
        val next = SitTogether.nextSit()
        val countdown = SitTogether.countdownText(next)
        provideContent {
            WidgetContent(
                quoteText = quoteText,
                sitLabel = next.sit.label,
                countdown = countdown
            )
        }
    }
}

@Composable
private fun WidgetContent(quoteText: String, sitLabel: String, countdown: String) {
    val context = LocalContext.current
    Column(
        modifier = GlanceModifier.fillMaxSize().padding(14.dp),
        verticalAlignment = Alignment.Top,
        horizontalAlignment = Alignment.Start
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                provider = ImageProvider(R.drawable.art_front),
                contentDescription = "Kriyaba medallion",
                contentScale = ContentScale.Crop,
                modifier = GlanceModifier.size(40.dp)
            )
            Spacer(GlanceModifier.size(8.dp))
            Text(
                text = "Kriya Breathing",
                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold)
            )
        }
        Spacer(GlanceModifier.height(6.dp))
        Text(
            text = quoteText,
            maxLines = 4,
            style = TextStyle(fontSize = 13.sp, fontStyle = FontStyle.Italic),
            modifier = GlanceModifier.fillMaxWidth()
                .clickable(actionStartActivity(DeepLinks.intent(context, DeepLinks.ACTION_BREATHE)))
        )
        Spacer(GlanceModifier.height(10.dp))
        Text(
            text = "Sit now — 3 min Hong-Sau",
            style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold),
            modifier = GlanceModifier.fillMaxWidth()
                .clickable(actionStartActivity(DeepLinks.hongSau3Min(context)))
        )
        Spacer(GlanceModifier.height(8.dp))
        Text(
            text = "$sitLabel · $countdown",
            style = TextStyle(fontSize = 12.sp),
            modifier = GlanceModifier.fillMaxWidth()
                .clickable(actionStartActivity(DeepLinks.sitTogether(context)))
        )
    }
}

class KriyaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = KriyaWidget()
}

/** Refresh helper for app start / midnight rollover (UI slice may call). */
object KriyaWidgetUpdater {
    suspend fun refresh(context: Context) {
        val manager = GlanceAppWidgetManager(context)
        val ids = manager.getGlanceIds(KriyaWidget::class.java)
        val widget = KriyaWidget()
        ids.forEach { widget.update(context, it) }
    }
}
