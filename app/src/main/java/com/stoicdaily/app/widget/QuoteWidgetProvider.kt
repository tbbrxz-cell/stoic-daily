package com.stoicdaily.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import com.stoicdaily.app.data.CurrentQuoteStore
import com.stoicdaily.app.data.QuoteRotator
import com.stoicdaily.app.data.StreakStore
import com.stoicdaily.app.scheduler.QuoteScheduler

class QuoteWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        appWidgetIds.forEach { id ->
            WidgetUpdater.update(context, id)
        }
        QuoteScheduler.ensureScheduled(context)
        if (CurrentQuoteStore(context).load() == null) {
            QuoteRotator.rotateAsync(context)
        }
    }

    override fun onEnabled(context: Context) {
        QuoteScheduler.ensureScheduled(context)
        if (CurrentQuoteStore(context).load() == null) {
            QuoteRotator.rotateAsync(context)
        }
    }

    override fun onDisabled(context: Context) {
        QuoteScheduler.cancelIfUnused(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        WidgetUpdater.update(context, appWidgetId)
    }
}
