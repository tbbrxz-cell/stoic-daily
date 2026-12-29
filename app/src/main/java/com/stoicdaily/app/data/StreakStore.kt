package com.stoicdaily.app.data

import android.content.Context
import java.time.LocalDate

/**
 * A gentle daily streak. It counts distinct days on which the app or widget
 * was opened, not the number of rotations, so it never rewards idle refresh.
 *
 * Also keeps the best streak, the total number of reading days and the set
 * of recent days for the streak detail dialog.
 */
class StreakStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    data class StreakInfo(
        val current: Int,
        val best: Int,
        val totalDays: Int,
        val recentDays: Set<Long>,
    )

    fun touch(): Int {
        val today = LocalDate.now().toEpochDay()
        val todayKey = today.toString()
        val last = prefs.getLong(KEY_LAST_DAY, Long.MIN_VALUE)
        val stored = prefs.getInt(KEY_STREAK, 0)
        val next = when {
            last == today -> stored.coerceAtLeast(1)
            last == today - 1 -> stored + 1
            else -> 1
        }
        val days = prefs.getStringSet(KEY_DAYS, null)?.toMutableSet() ?: mutableSetOf()
        val added = days.add(todayKey)
        val storedTotal = prefs.getInt(KEY_TOTAL, 0)
        val total = when {
            added -> maxOf(storedTotal + 1, days.size, next)
            storedTotal == 0 -> maxOf(days.size, next)
            else -> storedTotal
        }
        val best = maxOf(prefs.getInt(KEY_BEST, 0), next)
        // Keep only the most recent 90 days for the activity display.
        val trimmed = days.filter { day ->
            (day.toLongOrNull() ?: 0L) >= today - HISTORY_DAYS
        }.toSet()
        prefs.edit()
            .putLong(KEY_LAST_DAY, today)
            .putInt(KEY_STREAK, next)
            .putInt(KEY_BEST, best)
            .putInt(KEY_TOTAL, total)
            .putStringSet(KEY_DAYS, trimmed)
            .apply()
        return next
    }

    fun current(): Int {
        val today = LocalDate.now().toEpochDay()
        val last = prefs.getLong(KEY_LAST_DAY, Long.MIN_VALUE)
        if (last != today && last != today - 1) return 0
        return prefs.getInt(KEY_STREAK, 0)
    }

    fun info(): StreakInfo {
        val current = current()
        val days = prefs.getStringSet(KEY_DAYS, emptySet()).orEmpty()
            .mapNotNull { it.toLongOrNull() }
            .toSet()
        return StreakInfo(
            current = current,
            best = maxOf(prefs.getInt(KEY_BEST, 0), current),
            totalDays = maxOf(prefs.getInt(KEY_TOTAL, 0), days.size, current),
            recentDays = days,
        )
    }

    companion object {
        private const val PREFS_NAME = "streak"
        private const val KEY_LAST_DAY = "last_day"
        private const val KEY_STREAK = "streak"
        private const val KEY_BEST = "best_streak"
        private const val KEY_TOTAL = "total_days"
        private const val KEY_DAYS = "recent_days"
        private const val HISTORY_DAYS = 90L
    }
}
