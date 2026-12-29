package com.stoicdaily.app.data

import android.content.Context
import com.stoicdaily.app.scheduler.QuoteScheduler
import com.stoicdaily.app.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Rotates the current quote and fans the change out to the widget and the
 * next alarm.
 */
object QuoteRotator {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun rotateAsync(context: Context, forceWidget: Boolean = false) {
        val appContext = context.applicationContext
        scope.launch {
            runCatching { rotate(appContext, forceWidget) }
        }
    }

    suspend fun rotate(context: Context, forceWidget: Boolean = false): Quote? {
        val appContext = context.applicationContext
        val settings = SettingsRepository.getInstance(appContext).settings.value
        val repository = QuoteRepository.getInstance(appContext)
        repository.ensureLoaded()

        val current = CurrentQuoteStore(appContext).load()
        val next = repository.randomQuote(
            categories = settings.selectedCategories,
            mode = settings.contentMode,
            excludeId = current?.id,
            personalQuotes = JournalRepository.getInstance(appContext).quotes(),
            includePersonal = settings.journalInRotation,
        ) ?: return null

        CurrentQuoteStore(appContext).save(next)
        if (settings.widgetEnabled || forceWidget) {
            WidgetUpdater.updateAll(appContext)
        }
        QuoteScheduler.schedule(appContext)
        return next
    }
}
