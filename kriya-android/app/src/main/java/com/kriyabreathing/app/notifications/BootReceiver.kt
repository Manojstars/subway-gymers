package com.kriyabreathing.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Re-arms all reminder schedules after reboot or app update
 * (v0.2.0). WorkManager work already survives reboot; this receiver
 * is the second safety net that rebuilds schedules from the saved
 * choices even if work was pruned.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED ->
                ReminderScheduler.ensureAllScheduled(context)
        }
    }
}
