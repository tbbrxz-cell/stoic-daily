package com.stoicdaily.app.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.stoicdaily.app.notification.NotificationHelper
import com.stoicdaily.app.scheduler.NotificationScheduler
import com.stoicdaily.app.scheduler.QuoteScheduler
import com.stoicdaily.app.widget.WidgetFont
import com.stoicdaily.app.widget.WidgetLayout
import com.stoicdaily.app.widget.WidgetTheme
import com.stoicdaily.app.widget.WidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class AppSettings(
    val autoRotate: Boolean = true,
    val updateIntervalMinutes: Int = 10,
    val widgetEnabled: Boolean = true,
    val notificationsEnabled: Boolean = false,
    val widgetTheme: WidgetTheme = WidgetTheme.MIDNIGHT,
    val widgetLayout: WidgetLayout = WidgetLayout.CLASSIC,
    val widgetFontId: String = WidgetFont.default.id,
    val widgetTextSize: Int = 17,
    val widgetOverlayAlpha: Int = 45,
    val widgetBackgroundPath: String = "",
    val contentMode: ContentMode = ContentMode.BOTH,
    val selectedCategories: Set<String> = QuoteCategories.all.toSet(),
    val showAuthorOnWidget: Boolean = true,
    val showCategoryOnWidget: Boolean = true,
    val showHijriOnWidget: Boolean = true,
    val showMarkOnWidget: Boolean = true,
    val showRuleOnWidget: Boolean = true,
    val showLabelOnWidget: Boolean = true,
    val readingTextScale: Int = 1,
    val journalInRotation: Boolean = true,
    val notificationTimes: List<String> = listOf("09:00"),
)

/**
 * Persisted app settings plus a hot StateFlow for Compose and the widget.
 */
class SettingsRepository private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())
    private val mainHandler = Handler(Looper.getMainLooper())
    private val refreshWidgets = Runnable { WidgetUpdater.updateAll(appContext) }
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun setAutoRotate(enabled: Boolean) {
        persist(_settings.value.copy(autoRotate = enabled))
        QuoteScheduler.schedule(appContext)
    }

    fun setUpdateInterval(minutes: Int) {
        persist(_settings.value.copy(updateIntervalMinutes = minutes.coerceIn(5, 60)))
        QuoteScheduler.schedule(appContext)
    }

    fun setWidgetEnabled(enabled: Boolean) {
        persist(_settings.value.copy(widgetEnabled = enabled))
        QuoteScheduler.schedule(appContext)
        if (enabled) WidgetUpdater.updateAll(appContext)
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        persist(_settings.value.copy(notificationsEnabled = enabled))
        if (enabled) {
            NotificationScheduler.schedule(appContext)
        } else {
            NotificationScheduler.cancel(appContext)
            NotificationHelper.cancel(appContext)
        }
    }

    fun setNotificationTimes(times: List<String>) {
        val clean = times
            .mapNotNull { NotificationScheduler.parseTime(it) }
            .map { NotificationScheduler.formatTime(it) }
            .distinct()
            .sorted()
            .take(NotificationScheduler.MAX_TIMES)
        persist(_settings.value.copy(notificationTimes = clean))
        NotificationScheduler.schedule(appContext)
    }

    fun setJournalInRotation(enabled: Boolean) {
        persist(_settings.value.copy(journalInRotation = enabled))
    }

    fun setWidgetTheme(theme: WidgetTheme) {
        persist(_settings.value.copy(widgetTheme = theme))
        scheduleWidgetRefresh()
    }

    fun setWidgetTextSize(sizeSp: Int) {
        persist(_settings.value.copy(widgetTextSize = sizeSp.coerceIn(13, 26)))
        scheduleWidgetRefresh()
    }

    fun setWidgetFont(font: WidgetFont) {
        persist(_settings.value.copy(widgetFontId = font.id))
        scheduleWidgetRefresh()
    }

    fun setWidgetLayout(layout: WidgetLayout) {
        persist(_settings.value.copy(widgetLayout = layout))
        scheduleWidgetRefresh()
    }

    fun setWidgetOverlayAlpha(alpha: Int) {
        persist(_settings.value.copy(widgetOverlayAlpha = alpha.coerceIn(0, 80)))
        scheduleWidgetRefresh()
    }

    fun setWidgetBackgroundPath(path: String) {
        persist(_settings.value.copy(widgetBackgroundPath = path))
        scheduleWidgetRefresh()
    }

    private fun scheduleWidgetRefresh(delayMs: Long = 140L) {
        mainHandler.removeCallbacks(refreshWidgets)
        mainHandler.postDelayed(refreshWidgets, delayMs)
    }

    fun setContentMode(mode: ContentMode) {
        persist(_settings.value.copy(contentMode = mode))
    }

    fun setSelectedCategories(categories: Set<String>) {
        val safe = categories.intersect(QuoteCategories.all.toSet())
            .ifEmpty { QuoteCategories.all.toSet() }
        persist(_settings.value.copy(selectedCategories = safe))
    }

    fun setShowAuthorOnWidget(show: Boolean) {
        persist(_settings.value.copy(showAuthorOnWidget = show))
        scheduleWidgetRefresh()
    }

    fun setShowCategoryOnWidget(show: Boolean) {
        persist(_settings.value.copy(showCategoryOnWidget = show))
        scheduleWidgetRefresh()
    }

    fun setShowHijriOnWidget(show: Boolean) {
        persist(_settings.value.copy(showHijriOnWidget = show))
        scheduleWidgetRefresh()
    }

    fun setShowMarkOnWidget(show: Boolean) {
        persist(_settings.value.copy(showMarkOnWidget = show))
        scheduleWidgetRefresh()
    }

    fun setShowRuleOnWidget(show: Boolean) {
        persist(_settings.value.copy(showRuleOnWidget = show))
        scheduleWidgetRefresh()
    }

    fun setShowLabelOnWidget(show: Boolean) {
        persist(_settings.value.copy(showLabelOnWidget = show))
        scheduleWidgetRefresh()
    }

    fun setReadingTextScale(scale: Int) {
        persist(_settings.value.copy(readingTextScale = scale.coerceIn(0, 2)))
    }

    fun reset() {
        val previousBackground = _settings.value.widgetBackgroundPath
        prefs.edit().clear().apply()
        if (previousBackground.isNotBlank()) {
            runCatching { File(previousBackground).delete() }
        }
        val defaults = AppSettings()
        persist(defaults)
        QuoteScheduler.schedule(appContext)
        NotificationScheduler.cancel(appContext)
        WidgetUpdater.updateAll(appContext)
        NotificationHelper.cancel(appContext)
    }

    private fun persist(settings: AppSettings) {
        prefs.edit()
            .putBoolean(KEY_AUTO_ROTATE, settings.autoRotate)
            .putInt(KEY_UPDATE_INTERVAL, settings.updateIntervalMinutes)
            .putBoolean(KEY_WIDGET_ENABLED, settings.widgetEnabled)
            .putBoolean(KEY_NOTIFICATIONS_ENABLED, settings.notificationsEnabled)
            .putString(KEY_WIDGET_THEME, settings.widgetTheme.id)
            .putString(KEY_WIDGET_LAYOUT, settings.widgetLayout.id)
            .putInt(KEY_WIDGET_TEXT_SIZE, settings.widgetTextSize)
            .putString(KEY_WIDGET_FONT, settings.widgetFontId)
            .putInt(KEY_WIDGET_OVERLAY, settings.widgetOverlayAlpha)
            .putString(KEY_WIDGET_BACKGROUND, settings.widgetBackgroundPath)
            .putString(KEY_CONTENT_MODE, settings.contentMode.id)
            .putStringSet(KEY_CATEGORIES, settings.selectedCategories)
            .putBoolean(KEY_SHOW_AUTHOR, settings.showAuthorOnWidget)
            .putBoolean(KEY_SHOW_CATEGORY, settings.showCategoryOnWidget)
            .putBoolean(KEY_SHOW_HIJRI, settings.showHijriOnWidget)
            .putBoolean(KEY_SHOW_MARK, settings.showMarkOnWidget)
            .putBoolean(KEY_SHOW_RULE, settings.showRuleOnWidget)
            .putBoolean(KEY_SHOW_LABEL, settings.showLabelOnWidget)
            .putInt(KEY_READING_TEXT_SCALE, settings.readingTextScale)
            .putBoolean(KEY_JOURNAL_IN_ROTATION, settings.journalInRotation)
            .putString(KEY_NOTIFICATION_TIMES, settings.notificationTimes.joinToString(","))
            .apply()
        _settings.value = settings
    }

    private fun read(): AppSettings {
        val categories = prefs.getStringSet(KEY_CATEGORIES, null)
            ?.filter { it in QuoteCategories.all }
            ?.toSet()
            ?.ifEmpty { QuoteCategories.all.toSet() }
            ?: QuoteCategories.all.toSet()
        return AppSettings(
            autoRotate = prefs.getBoolean(KEY_AUTO_ROTATE, true),
            updateIntervalMinutes = prefs.getInt(KEY_UPDATE_INTERVAL, 10).coerceIn(5, 60),
            widgetEnabled = prefs.getBoolean(KEY_WIDGET_ENABLED, true),
            notificationsEnabled = prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, false),
            widgetTheme = WidgetTheme.fromId(prefs.getString(KEY_WIDGET_THEME, null)),
            widgetLayout = WidgetLayout.fromId(prefs.getString(KEY_WIDGET_LAYOUT, null)),
            widgetTextSize = prefs.getInt(KEY_WIDGET_TEXT_SIZE, 17).coerceIn(13, 26),
            widgetFontId = prefs.getString(KEY_WIDGET_FONT, WidgetFont.default.id)
                .let { WidgetFont.fromId(it).id },
            widgetOverlayAlpha = prefs.getInt(KEY_WIDGET_OVERLAY, 45).coerceIn(0, 80),
            widgetBackgroundPath = prefs.getString(KEY_WIDGET_BACKGROUND, "").orEmpty(),
            contentMode = ContentMode.fromId(prefs.getString(KEY_CONTENT_MODE, null)),
            selectedCategories = categories,
            showAuthorOnWidget = prefs.getBoolean(KEY_SHOW_AUTHOR, true),
            showCategoryOnWidget = prefs.getBoolean(KEY_SHOW_CATEGORY, true),
            showHijriOnWidget = prefs.getBoolean(KEY_SHOW_HIJRI, true),
            showMarkOnWidget = prefs.getBoolean(KEY_SHOW_MARK, true),
            showRuleOnWidget = prefs.getBoolean(KEY_SHOW_RULE, true),
            showLabelOnWidget = prefs.getBoolean(KEY_SHOW_LABEL, true),
            readingTextScale = prefs.getInt(KEY_READING_TEXT_SCALE, 1).coerceIn(0, 2),
            journalInRotation = prefs.getBoolean(KEY_JOURNAL_IN_ROTATION, true),
            notificationTimes = prefs.getString(KEY_NOTIFICATION_TIMES, "09:00")
                .orEmpty()
                .split(",")
                .mapNotNull { NotificationScheduler.parseTime(it) }
                .map { NotificationScheduler.formatTime(it) }
                .distinct()
                .sorted()
                .take(NotificationScheduler.MAX_TIMES),
        )
    }

    companion object {
        private const val PREFS_NAME = "settings"
        private const val KEY_AUTO_ROTATE = "auto_rotate"
        private const val KEY_UPDATE_INTERVAL = "update_interval"
        private const val KEY_WIDGET_ENABLED = "widget_enabled"
        private const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
        private const val KEY_WIDGET_THEME = "widget_theme"
        private const val KEY_WIDGET_LAYOUT = "widget_layout"
        private const val KEY_WIDGET_TEXT_SIZE = "widget_text_size"
        private const val KEY_WIDGET_FONT = "widget_font"
        private const val KEY_WIDGET_OVERLAY = "widget_overlay_alpha"
        private const val KEY_WIDGET_BACKGROUND = "widget_background_path"
        private const val KEY_CONTENT_MODE = "content_mode"
        private const val KEY_CATEGORIES = "categories"
        private const val KEY_SHOW_AUTHOR = "show_author"
        private const val KEY_SHOW_CATEGORY = "show_category"
        private const val KEY_SHOW_HIJRI = "show_hijri"
        private const val KEY_SHOW_MARK = "show_mark"
        private const val KEY_SHOW_RULE = "show_rule"
        private const val KEY_SHOW_LABEL = "show_label"
        private const val KEY_READING_TEXT_SCALE = "reading_text_scale"
        private const val KEY_JOURNAL_IN_ROTATION = "journal_in_rotation"
        private const val KEY_NOTIFICATION_TIMES = "notification_times"

        @Volatile
        private var instance: SettingsRepository? = null

        fun getInstance(context: Context): SettingsRepository {
            return instance ?: synchronized(this) {
                instance ?: SettingsRepository(context).also { instance = it }
            }
        }
    }
}
