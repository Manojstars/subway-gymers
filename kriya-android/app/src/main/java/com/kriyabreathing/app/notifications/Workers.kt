package com.kriyabreathing.app.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.kriyabreathing.app.R
import com.kriyabreathing.app.data.Prefs
import com.kriyabreathing.app.platform.DeepLinks
import kotlinx.coroutines.flow.first

/** Shows the presence reminder, then re-arms tomorrow's slot. */
class PresenceWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        PresenceReminders.show(applicationContext)
        val prefs = Prefs(applicationContext)
        if (prefs.presenceOn.first()) {
            ReminderScheduler.schedulePresence(
                applicationContext, prefs.presenceTimes.first()
            )
        }
        return Result.success()
    }
}

/** Shows the Sit Together reminder, then re-arms for the next sit. */
class SitTogetherWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        SitTogetherReminder.show(applicationContext)
        val prefs = Prefs(applicationContext)
        if (prefs.sitTogetherReminder.first()) {
            ReminderScheduler.scheduleSitTogether(applicationContext)
        }
        return Result.success()
    }
}

/**
 * Pure win-back decision (unit-tested): speak only after a 3-day
 * lapse, at most once a week, and only to someone who has sat before.
 * Invitation copy, never guilt — the panel's standing rule.
 */
object WinbackLogic {
    const val LAPSE_DAYS = 3L
    const val MIN_GAP_DAYS = 7L
    private const val DAY_MS = 24L * 60 * 60 * 1000

    fun shouldSend(
        nowMillis: Long,
        lastSitAtMillis: Long,
        lastSentAtMillis: Long,
        sessionCount: Int,
        remindersEnabled: Boolean
    ): Boolean {
        if (!remindersEnabled) return false
        if (sessionCount <= 0 || lastSitAtMillis <= 0L) return false
        if (nowMillis - lastSitAtMillis < LAPSE_DAYS * DAY_MS) return false
        if (lastSentAtMillis > 0L && nowMillis - lastSentAtMillis < MIN_GAP_DAYS * DAY_MS) {
            return false
        }
        return true
    }
}

/** Daily lapse check; sends the gentle win-back at most once a week. */
class WinbackWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        val now = System.currentTimeMillis()
        val send = WinbackLogic.shouldSend(
            nowMillis = now,
            lastSitAtMillis = prefs.lastSitAt.first(),
            lastSentAtMillis = prefs.winbackLastSentAt.first(),
            sessionCount = prefs.totalSessions.first(),
            remindersEnabled = prefs.retentionRemindersEnabled.first()
        )
        if (send) {
            RetentionNotifications.show(
                applicationContext,
                notificationId = 4401,
                title = prefs.winbackTitle.first(),
                body = prefs.winbackBody.first(),
                deepLink = DeepLinks.hongSau3Min(applicationContext)
            )
            prefs.setWinbackSent(now)
        }
        return Result.success()
    }
}

/** Sunday 19:00 introspection invitation; re-arms for next Sunday. */
class SundayIntrospectionWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        if (prefs.retentionRemindersEnabled.first() && prefs.totalSessions.first() > 0) {
            RetentionNotifications.show(
                applicationContext,
                notificationId = 4402,
                title = prefs.introspectionTitle.first(),
                body = prefs.introspectionBody.first(),
                deepLink = DeepLinks.diary(applicationContext)
            )
        }
        ReminderScheduler.scheduleSundayIntrospection(applicationContext)
        return Result.success()
    }
}

/** Shared gentle-notification rendering for retention workers. */
object RetentionNotifications {

    fun show(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        deepLink: android.content.Intent
    ) {
        PresenceReminders.ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, notificationId, deepLink,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, PresenceReminders.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        context.getSystemService(NotificationManager::class.java)
            .notify(notificationId, notification)
    }
}
