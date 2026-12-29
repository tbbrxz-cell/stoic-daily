package com.stoicdaily.app.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.stoicdaily.app.data.SettingsRepository
import com.stoicdaily.app.receiver.DailyQuoteReceiver
import java.time.LocalTime
import java.time.ZonedDateTime

/**
 * One alarm per reader-chosen time. Each alarm is re-armed for the next day by
 * [DailyQuoteReceiver], so changing a time or disabling notifications is the
 * only thing that can leave a stale alarm behind.
 */
object NotificationScheduler {

    const val ACTION_DAILY_QUOTE = "com.stoicdaily.app.action.DAILY_QUOTE"
    const val EXTRA_INDEX = "slot_index"
    const val MAX_TIMES = 8

    private const val REQUEST_BASE = 6100
    private const val PREFS_NAME = "notification_times"

    fun schedule(context: Context) {
        val appContext = context.applicationContext
        val settings = SettingsRepository.getInstance(appContext).settings.value
        cancel(appContext)
        if (!settings.notificationsEnabled) return

        val times = settings.notificationTimes.take(MAX_TIMES)
        if (times.isEmpty()) return

        val alarmManager = appContext.getSystemService(AlarmManager::class.java) ?: return
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()
        val editor = prefs(appContext).edit().clear()

        times.forEachIndexed { index, raw ->
            val time = parseTime(raw) ?: return@forEachIndexed
            val triggerAt = nextTriggerAt(time)
            val pendingIntent = pendingIntent(appContext, index)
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
                    // The permission can be revoked between the check and call.
                }
            }
            if (!scheduled) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent,
                )
            }
            editor.putLong("slot_$index", triggerAt)
        }
        editor.apply()
    }

    /** Called after the app is updated, after a reboot, or after a time change. */
    fun ensureScheduled(context: Context) {
        val settings = SettingsRepository.getInstance(context.applicationContext)
            .settings.value
        if (!settings.notificationsEnabled || settings.notificationTimes.isEmpty()) {
            cancel(context)
            return
        }
        schedule(context)
    }

    fun cancel(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(AlarmManager::class.java)
        for (index in 0 until MAX_TIMES) {
            alarmManager?.cancel(pendingIntent(appContext, index))
        }
        prefs(appContext).edit().clear().apply()
    }

    fun nextTriggerAt(time: LocalTime): Long {
        val now = ZonedDateTime.now()
        var next = now
            .withHour(time.hour)
            .withMinute(time.minute)
            .withSecond(0)
            .withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return next.toInstant().toEpochMilli()
    }

    fun parseTime(raw: String): LocalTime? = runCatching {
        val parts = raw.trim().split(":")
        if (parts.size != 2) return@runCatching null
        val hour = parts[0].toInt()
        val minute = parts[1].toInt()
        if (hour !in 0..23 || minute !in 0..59) return@runCatching null
        LocalTime.of(hour, minute)
    }.getOrNull()

    fun formatTime(time: LocalTime): String =
        String.format(java.util.Locale.US, "%02d:%02d", time.hour, time.minute)

    private fun pendingIntent(context: Context, index: Int): PendingIntent {
        val intent = Intent(context, DailyQuoteReceiver::class.java).apply {
            action = ACTION_DAILY_QUOTE
            putExtra(EXTRA_INDEX, index)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_BASE + index,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
