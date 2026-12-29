package com.stoicdaily.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.stoicdaily.app.data.CurrentQuoteStore
import com.stoicdaily.app.data.QuoteRotator
import com.stoicdaily.app.data.SettingsRepository
import com.stoicdaily.app.notification.NotificationHelper
import com.stoicdaily.app.scheduler.NotificationScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Delivers the reflection at one of the reader's chosen times, then arms the
 * same slot for tomorrow. Notification permission is checked by the helper.
 */
class DailyQuoteReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != NotificationScheduler.ACTION_DAILY_QUOTE) return
        val appContext = context.applicationContext
        val settings = SettingsRepository.getInstance(appContext).settings.value
        if (!settings.notificationsEnabled) {
            NotificationScheduler.cancel(appContext)
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val rotated = QuoteRotator.rotate(appContext, forceWidget = false)
                val quote = rotated ?: CurrentQuoteStore(appContext).load()
                if (quote != null) {
                    NotificationHelper.showQuote(appContext, quote)
                }
            } finally {
                NotificationScheduler.schedule(appContext)
                pendingResult.finish()
            }
        }
    }
}
