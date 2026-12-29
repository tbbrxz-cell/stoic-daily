package com.stoicdaily.app.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import com.stoicdaily.app.data.SettingsRepository
import com.stoicdaily.app.receiver.QuoteAlarmReceiver
import com.stoicdaily.app.widget.QuoteWidgetProvider

/**
 * Schedules one-shot rotation alarms.
 *
 * Android does not guarantee exact delivery in the background. If the exact
 * alarm permission is available we use [AlarmManager.setExactAndAllowWhileIdle];
 * otherwise we fall back to [AlarmManager.setAndAllowWhileIdle], which may be
 * delayed by Doze or battery optimisation.
 */
object QuoteScheduler {

    const val ACTION_ROTATE = "com.stoicdaily.app.action.ROTATE"
    private const val REQUEST_CODE = 4101
    private const val PREFS_NAME = "scheduler"
    private const val KEY_NEXT_ALARM = "next_alarm_at"

    fun schedule(context: Context) {
        val appContext = context.applicationContext
        val settings = SettingsRepository.getInstance(appContext).settings.value
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = pendingIntent(appContext)
        alarmManager.cancel(pendingIntent)

        if (!shouldRun(appContext)) {
            prefs(appContext).edit().remove(KEY_NEXT_ALARM).apply()
            return
        }

        val intervalMs = settings.updateIntervalMinutes.coerceIn(5, 60) * 60_000L
        val triggerAt = System.currentTimeMillis() + intervalMs
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()

        var scheduled = false
        if (exactAllowed) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent,
                )
                scheduled = true
            } catch (_: SecurityException) {
                // Access can be revoked between the check and the call.
            }
        }
        if (!scheduled) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent,
            )
        }
        prefs(appContext).edit().putLong(KEY_NEXT_ALARM, triggerAt).apply()
    }

    /** Schedule only when there is no live future alarm, so app launches do not reset it. */
    fun ensureScheduled(context: Context) {
        val appContext = context.applicationContext
        if (!shouldRun(appContext)) {
            cancel(appContext)
            return
        }
        val next = prefs(appContext).getLong(KEY_NEXT_ALARM, 0L)
        if (next <= System.currentTimeMillis() || !hasPendingAlarm(appContext)) {
            schedule(appContext)
        }
    }

    fun hasWidgets(context: Context): Boolean {
        val manager = context.getSystemService(AppWidgetManager::class.java) ?: return false
        return manager.getAppWidgetIds(
            ComponentName(context, QuoteWidgetProvider::class.java),
        ).isNotEmpty()
    }

    fun shouldRun(context: Context): Boolean {
        val settings = SettingsRepository.getInstance(context).settings.value
        if (!settings.autoRotate) return false
        // Notification times have their own alarms. Rotation only needs to run
        // in the background when a home-screen widget is actually present.
        return settings.widgetEnabled && hasWidgets(context)
    }

    fun cancelIfUnused(context: Context) {
        if (!shouldRun(context.applicationContext)) cancel(context.applicationContext)
    }

    fun cancel(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.cancel(pendingIntent(appContext))
        prefs(appContext).edit().remove(KEY_NEXT_ALARM).apply()
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true
    }

    /**
     * PendingIntents do not survive a reboot, an app update or a force-stop.
     * If the cached trigger time is still in the future but the PendingIntent
     * is gone, the alarm must be registered again.
     */
    private fun hasPendingAlarm(context: Context): Boolean {
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            alarmIntent(context),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) != null
    }

    private fun alarmIntent(context: Context): Intent =
        Intent(context, QuoteAlarmReceiver::class.java).apply {
            action = ACTION_ROTATE
        }

    private fun pendingIntent(context: Context): PendingIntent {
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            alarmIntent(context),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
