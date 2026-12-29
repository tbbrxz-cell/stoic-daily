package com.stoicdaily.app

import android.app.Application
import com.stoicdaily.app.notification.NotificationHelper
import com.stoicdaily.app.scheduler.NotificationScheduler
import com.stoicdaily.app.scheduler.QuoteScheduler
import com.stoicdaily.app.widget.WidgetUpdater

class StoicDailyApp : Application() {

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannel(this)
        QuoteScheduler.ensureScheduled(this)
        NotificationScheduler.ensureScheduled(this)
        WidgetUpdater.updateAll(this)
    }
}
