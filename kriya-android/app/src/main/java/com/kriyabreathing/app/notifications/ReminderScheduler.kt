package com.kriyabreathing.app.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.kriyabreathing.app.data.SitTogether
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * WorkManager scheduling backend (v0.2.0). Replaces the AlarmManager
 * path as the primary mechanism: WorkManager work survives reboot,
 * process death and app updates; [BootReceiver] re-arms everything
 * from the saved choices as a second safety net. The old receivers
 * remain as a fallback if WorkManager enqueue ever fails.
 */
object ReminderScheduler {

    const val KEY_TIME = "presence_time"
    const val KEY_SLOT = "presence_slot"

    private const val PRESENCE_PREFIX = "presence_reminder_"
    private const val SIT_TOGETHER_WORK = "sit_together_reminder"
    private const val WINBACK_WORK = "winback_check"
    private const val INTROSPECTION_WORK = "sunday_introspection"

    /** Schedules one one-time worker per chosen presence time (max 3). */
    fun schedulePresence(context: Context, times: List<String>) {
        val wm = WorkManager.getInstance(context)
        cancelPresence(context)
        times.take(3).forEachIndexed { index, hhmm ->
            val delay = millisUntilNext(hhmm) ?: return@forEachIndexed
            val request = OneTimeWorkRequestBuilder<PresenceWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(KEY_TIME to hhmm, KEY_SLOT to index))
                .addTag(PRESENCE_PREFIX + index)
                .build()
            wm.enqueueUniqueWork(
                PRESENCE_PREFIX + index, ExistingWorkPolicy.REPLACE, request
            )
        }
    }

    fun cancelPresence(context: Context) {
        val wm = WorkManager.getInstance(context)
        repeat(3) { wm.cancelUniqueWork(PRESENCE_PREFIX + it) }
    }

    /** One-time worker 10 minutes before the next Sit Together. */
    fun scheduleSitTogether(context: Context) {
        val next = SitTogether.nextSit()
        val trigger = next.start.minusMinutes(10).toInstant().toEpochMilli()
        val delay = (trigger - System.currentTimeMillis()).coerceAtLeast(0L)
        val request = OneTimeWorkRequestBuilder<SitTogetherWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            SIT_TOGETHER_WORK, ExistingWorkPolicy.REPLACE, request
        )
    }

    fun cancelSitTogether(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(SIT_TOGETHER_WORK)
    }

    /** Daily lapse check; the worker itself decides whether to speak. */
    fun scheduleWinback(context: Context) {
        val request = PeriodicWorkRequestBuilder<WinbackWorker>(
            1, TimeUnit.DAYS, 6, TimeUnit.HOURS
        ).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WINBACK_WORK, ExistingPeriodicWorkPolicy.KEEP, request
        )
    }

    /** Next Sunday 19:00 local; the worker re-arms the following week. */
    fun scheduleSundayIntrospection(context: Context) {
        val delay = millisUntilNextSunday19(LocalDateTime.now())
        val request = OneTimeWorkRequestBuilder<SundayIntrospectionWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            INTROSPECTION_WORK, ExistingWorkPolicy.REPLACE, request
        )
    }

    /**
     * Re-arms every schedule from saved state. Called on boot, after
     * app update, and safe to call from app start. Presence and Sit
     * Together choices are read from the synchronous mirror (the same
     * one the legacy receivers use); retention workers are always
     * armed and self-gate on Prefs.
     */
    fun ensureAllScheduled(context: Context) {
        val mirror = context.getSharedPreferences("presence_mirror", Context.MODE_PRIVATE)
        val presenceOn = mirror.getBoolean("on", false)
        val times = mirror.getString("times", "")
            ?.split(",")?.filter { it.isNotBlank() } ?: emptyList()
        if (presenceOn && times.isNotEmpty()) schedulePresence(context, times)
        if (mirror.getBoolean("sit_together", false)) scheduleSitTogether(context)
        scheduleWinback(context)
        scheduleSundayIntrospection(context)
    }

    internal fun millisUntilNext(hhmm: String): Long? {
        val time = runCatching { LocalTime.parse(hhmm) }.getOrNull() ?: return null
        var next = LocalDateTime.of(LocalDate.now(), time)
        if (!next.isAfter(LocalDateTime.now())) next = next.plusDays(1)
        return next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() -
            System.currentTimeMillis()
    }

    /** Milliseconds from [from] to the next Sunday 19:00 (strictly after). */
    fun millisUntilNextSunday19(from: LocalDateTime): Long {
        var candidate = LocalDateTime.of(from.toLocalDate(), LocalTime.of(19, 0))
        while (candidate.dayOfWeek != DayOfWeek.SUNDAY || !candidate.isAfter(from)) {
            candidate = candidate.plusDays(1)
        }
        return candidate.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() -
            from.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }
}
