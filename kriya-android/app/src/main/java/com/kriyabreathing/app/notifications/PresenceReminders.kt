package com.kriyabreathing.app.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.kriyabreathing.app.MainActivity
import com.kriyabreathing.app.R
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Presence reminders (panel selection): opt-in, at user-chosen times, a
 * soft chime and one remembrance line — pause, attention between the
 * eyebrows, remembrance of Babaji. Never nagging, never scolding.
 * Inexact alarms (setAndAllowWhileIdle) so no exact-alarm permission is
 * needed; each firing reschedules the next day.
 */
object PresenceReminders {

    const val CHANNEL_ID = "presence_reminders"
    const val LINE = "Pause. Breathe. Remember Babaji."
    private const val EXTRA_TIME = "presence_time"
    private const val REQUEST_BASE = 4100

    fun schedule(context: Context, times: List<String>) {
        cancelAll(context)
        ensureChannel(context)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        times.take(3).forEachIndexed { index, hhmm ->
            val trigger = nextOccurrence(hhmm) ?: return@forEachIndexed
            alarm.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, trigger,
                pendingIntent(context, index, hhmm)
            )
        }
    }

    fun cancelAll(context: Context) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        // Cancel the three possible slots; the time extra is not part of
        // PendingIntent identity, so a blank extra still matches.
        repeat(3) { index -> alarm.cancel(pendingIntent(context, index, "")) }
    }

    private fun pendingIntent(context: Context, index: Int, hhmm: String): PendingIntent {
        val intent = Intent(context, PresenceReceiver::class.java)
            .putExtra(EXTRA_TIME, hhmm)
        return PendingIntent.getBroadcast(
            context, REQUEST_BASE + index, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun nextOccurrence(hhmm: String): Long? {
        val time = runCatching { LocalTime.parse(hhmm) }.getOrNull() ?: return null
        var next = LocalDateTime.of(java.time.LocalDate.now(), time)
        if (!next.isAfter(LocalDateTime.now())) next = next.plusDays(1)
        return next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val chime = Uri.parse("android.resource://${context.packageName}/${R.raw.bowl_chime}")
        val channel = NotificationChannel(
            CHANNEL_ID, "Presence reminders", NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "A soft chime and a remembrance line, at times you choose."
            setSound(
                chime,
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            enableVibration(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun show(context: Context) {
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("A moment of presence")
            .setContentText(LINE)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$LINE\n\nThirty seconds: rest your attention between the eyebrows, and let the breath slow.")
            )
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.notify(4101, notification)
    }
}

class PresenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        PresenceReminders.show(context)
        // Reschedule tomorrow's reminders from the saved choices.
        val prefs = context.getSharedPreferences("presence_mirror", Context.MODE_PRIVATE)
        val on = prefs.getBoolean("on", false)
        val times = prefs.getString("times", "")?.split(",")?.filter { it.isNotBlank() }
            ?: emptyList()
        if (on && times.isNotEmpty()) PresenceReminders.schedule(context, times)
    }
}

/**
 * Sit Together reminder: a quiet notification 10 minutes before the
 * weekly shared sit. Opt-in; reschedules itself for the next sit.
 */
object SitTogetherReminder {

    private const val REQUEST = 4200

    fun schedule(context: Context) {
        PresenceReminders.ensureChannel(context)
        val next = com.kriyabreathing.app.data.SitTogether.nextSit()
        val trigger = next.start.minusMinutes(10)
            .toInstant().toEpochMilli()
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP, trigger, pendingIntent(context)
        )
    }

    fun cancel(context: Context) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.cancel(pendingIntent(context))
    }

    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context, REQUEST,
            Intent(context, SitTogetherReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun show(context: Context) {
        PresenceReminders.ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, 1,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, PresenceReminders.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("We sit together in 10 minutes")
            .setContentText("One silence, many hearts. Open Kriya Breathing to gather.")
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        context.getSystemService(NotificationManager::class.java)
            .notify(4201, notification)
    }
}

class SitTogetherReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        SitTogetherReminder.show(context)
        val prefs = context.getSharedPreferences("presence_mirror", Context.MODE_PRIVATE)
        if (prefs.getBoolean("sit_together", false)) {
            SitTogetherReminder.schedule(context)
        }
    }
}

/** Mirror of the DataStore choices for the receiver (sync read). */
object PresenceMirror {
    fun save(context: Context, on: Boolean, times: List<String>) {
        context.getSharedPreferences("presence_mirror", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("on", on)
            .putString("times", times.joinToString(","))
            .apply()
    }

    fun saveSitTogether(context: Context, on: Boolean) {
        context.getSharedPreferences("presence_mirror", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("sit_together", on)
            .apply()
    }
}
