package com.stoicdaily.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.stoicdaily.app.data.CurrentQuoteStore
import com.stoicdaily.app.data.FavoritesRepository
import com.stoicdaily.app.data.QuoteRotator
import com.stoicdaily.app.data.SettingsRepository
import com.stoicdaily.app.data.StreakStore
import com.stoicdaily.app.notification.NotificationHelper
import com.stoicdaily.app.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class QuoteActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        when (intent.action) {
            ACTION_NEXT -> {
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        StreakStore(appContext).touch()
                        val next = QuoteRotator.rotate(appContext, forceWidget = true)
                        if (next != null &&
                            SettingsRepository.getInstance(appContext)
                                .settings.value.notificationsEnabled
                        ) {
                            NotificationHelper.showQuote(appContext, next)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_SAVE -> {
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val current = CurrentQuoteStore(appContext).load()
                        if (current != null) {
                            FavoritesRepository.getInstance(appContext).toggle(current.id)
                            StreakStore(appContext).touch()
                            WidgetUpdater.updateAll(appContext)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_NEXT = "com.stoicdaily.app.action.NEXT"
        const val ACTION_SAVE = "com.stoicdaily.app.action.SAVE"
    }
}
