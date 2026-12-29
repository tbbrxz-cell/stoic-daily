package com.stoicdaily.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.stoicdaily.app.scheduler.NotificationScheduler
import com.stoicdaily.app.scheduler.QuoteScheduler
import com.stoicdaily.app.widget.WidgetUpdater

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> {
                QuoteScheduler.ensureScheduled(context)
                NotificationScheduler.ensureScheduled(context)
                WidgetUpdater.updateAll(context)
            }

            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            -> {
                // Re-anchor both schedules to the new wall clock.
                QuoteScheduler.schedule(context)
                NotificationScheduler.ensureScheduled(context)
                WidgetUpdater.updateAll(context)
            }
        }
    }
}
