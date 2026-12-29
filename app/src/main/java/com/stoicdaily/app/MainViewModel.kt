package com.stoicdaily.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.stoicdaily.app.data.AppSettings
import com.stoicdaily.app.data.ContentKind
import com.stoicdaily.app.data.ContentMode
import com.stoicdaily.app.data.CurrentQuoteStore
import com.stoicdaily.app.data.FavoritesRepository
import com.stoicdaily.app.data.JournalEntry
import com.stoicdaily.app.data.JournalRepository
import com.stoicdaily.app.data.Quote
import com.stoicdaily.app.data.QuoteCategories
import com.stoicdaily.app.data.QuoteRepository
import com.stoicdaily.app.data.SettingsRepository
import com.stoicdaily.app.data.StreakStore
import com.stoicdaily.app.notification.NotificationHelper
import com.stoicdaily.app.scheduler.QuoteScheduler
import com.stoicdaily.app.widget.WidgetFont
import com.stoicdaily.app.widget.WidgetLayout
import com.stoicdaily.app.widget.WidgetTheme
import com.stoicdaily.app.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application
    private val repository = QuoteRepository.getInstance(application)
    private val settingsRepository = SettingsRepository.getInstance(application)
    private val favoritesRepository = FavoritesRepository.getInstance(application)
    private val journalRepository = JournalRepository.getInstance(application)
    private val currentStore = CurrentQuoteStore(application)

    private val _quote = MutableStateFlow(currentStore.load())
    val quote: StateFlow<Quote?> = _quote.asStateFlow()

    private val _loading = MutableStateFlow(_quote.value == null)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _quoteCount = MutableStateFlow(0)
    val quoteCount: StateFlow<Int> = _quoteCount.asStateFlow()

    private val _hadithCount = MutableStateFlow(0)
    val hadithCount: StateFlow<Int> = _hadithCount.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsRepository.settings
    val favoriteIds: StateFlow<Set<String>> = favoritesRepository.ids
    val favoriteAssignments: StateFlow<Map<String, String>> = favoritesRepository.assignments
    val customCollections: StateFlow<List<String>> = favoritesRepository.customCollections
    val journalEntries: StateFlow<List<JournalEntry>> = journalRepository.entries

    private val streakStore = StreakStore(application)
    private val _streak = MutableStateFlow(streakStore.touch())
    val streak: StateFlow<Int> = _streak.asStateFlow()

    /** Detailed streak data for the streak dialog. Reads the persisted store. */
    val streakInfo: StreakStore.StreakInfo
        get() = streakStore.info()

    init {
        // The widget, notification "Next" action and background alarms all
        // write CurrentQuoteStore from this process. Following the store keeps
        // the reading screen in step while it is open, not only on resume.
        viewModelScope.launch {
            CurrentQuoteStore.changes.collect { changed ->
                if (changed != null && changed != _quote.value) _quote.value = changed
            }
        }
        viewModelScope.launch {
            repository.ensureLoaded()
            _quoteCount.value = repository.quotesCount()
            _hadithCount.value = repository.hadithsCount()
            val current = _quote.value
            if (current == null || !repository.isAllowed(
                    current,
                    settings.value.selectedCategories,
                    settings.value.contentMode,
                    includePersonal = settings.value.journalInRotation,
                )
            ) {
                val next = repository.randomQuote(
                    categories = settings.value.selectedCategories,
                    mode = settings.value.contentMode,
                    excludeId = current?.id,
                    personalQuotes = journalRepository.quotes(),
                    includePersonal = settings.value.journalInRotation,
                )
                if (next != null) {
                    currentStore.save(next)
                    _quote.value = next
                }
            }
            _loading.value = false
        }
    }

    /** Pick up a quote changed by the widget, notification or alarm. */
    fun refreshFromStore() {
        _streak.value = streakStore.touch()
        val stored = currentStore.load() ?: return
        if (stored.id != _quote.value?.id) _quote.value = stored
    }

    fun nextQuote() {
        viewModelScope.launch {
            repository.ensureLoaded()
            val next = repository.randomQuote(
                categories = settings.value.selectedCategories,
                mode = settings.value.contentMode,
                excludeId = _quote.value?.id,
                personalQuotes = journalRepository.quotes(),
                includePersonal = settings.value.journalInRotation,
            ) ?: return@launch
            currentStore.save(next)
            _quote.value = next
            WidgetUpdater.updateAll(app)
            QuoteScheduler.ensureScheduled(app)
        }
    }

    fun setAutoRotate(enabled: Boolean) = settingsRepository.setAutoRotate(enabled)

    fun setUpdateInterval(minutes: Int) = settingsRepository.setUpdateInterval(minutes)

    fun setWidgetEnabled(enabled: Boolean) = settingsRepository.setWidgetEnabled(enabled)

    fun setNotificationsEnabled(enabled: Boolean) = settingsRepository.setNotificationsEnabled(enabled)

    fun setWidgetTheme(theme: WidgetTheme) = settingsRepository.setWidgetTheme(theme)

    fun setWidgetLayout(layout: WidgetLayout) = settingsRepository.setWidgetLayout(layout)

    fun setWidgetTextSize(sizeSp: Int) = settingsRepository.setWidgetTextSize(sizeSp)

    fun setWidgetFont(font: WidgetFont) = settingsRepository.setWidgetFont(font)

    fun setWidgetOverlayAlpha(alpha: Int) = settingsRepository.setWidgetOverlayAlpha(alpha)

    fun setWidgetBackgroundPath(path: String) = settingsRepository.setWidgetBackgroundPath(path)

    fun setShowAuthorOnWidget(show: Boolean) = settingsRepository.setShowAuthorOnWidget(show)

    fun setShowCategoryOnWidget(show: Boolean) = settingsRepository.setShowCategoryOnWidget(show)

    fun setShowHijriOnWidget(show: Boolean) = settingsRepository.setShowHijriOnWidget(show)

    fun setShowMarkOnWidget(show: Boolean) = settingsRepository.setShowMarkOnWidget(show)

    fun setShowRuleOnWidget(show: Boolean) = settingsRepository.setShowRuleOnWidget(show)

    fun setShowLabelOnWidget(show: Boolean) = settingsRepository.setShowLabelOnWidget(show)

    fun setReadingTextScale(scale: Int) = settingsRepository.setReadingTextScale(scale)

    fun setJournalInRotation(enabled: Boolean) {
        settingsRepository.setJournalInRotation(enabled)
        if (!enabled && _quote.value?.personal == true) nextQuote()
    }

    fun setNotificationTimes(times: List<String>) =
        settingsRepository.setNotificationTimes(times)

    fun sendTestNotification() {
        NotificationHelper.createChannel(app)
        val quote = _quote.value ?: return
        NotificationHelper.showQuote(app, quote)
    }

    fun addJournalEntry(text: String, author: String): Boolean =
        journalRepository.add(text, author) != null

    fun updateJournalEntry(id: String, text: String, author: String): Boolean {
        val updated = journalRepository.update(id, text, author)
        if (updated && _quote.value?.id == id) {
            journalRepository.byId(id)?.let { entry ->
                val quote = entry.toQuote()
                currentStore.save(quote)
                _quote.value = quote
                WidgetUpdater.updateAll(app)
            }
        }
        return updated
    }

    fun deleteJournalEntry(id: String) {
        journalRepository.remove(id)
        favoritesRepository.remove(id)
        if (_quote.value?.id == id) nextQuote()
    }

    fun showJournalNow(id: String): Boolean {
        val entry = journalRepository.byId(id) ?: return false
        val quote = entry.toQuote()
        currentStore.save(quote)
        _quote.value = quote
        WidgetUpdater.updateAll(app)
        return true
    }

    /** Opens a searched reflection on the reading screen and widget. */
    fun showQuote(quote: Quote) {
        currentStore.save(quote)
        _quote.value = quote
        WidgetUpdater.updateAll(app)
    }

    suspend fun search(
        query: String,
        mode: ContentMode,
        categories: Set<String> = emptySet(),
    ): List<Quote> {
        repository.ensureLoaded()
        val personal = journalRepository.quotes()
        val includePersonal = settings.value.journalInRotation
        return withContext(Dispatchers.Default) {
            val found = repository.search(
                query = query,
                mode = mode,
                personalQuotes = personal,
                includePersonal = includePersonal,
            )
            if (categories.isEmpty()) {
                found
            } else {
                found.filter { quote -> quote.categories.any { it in categories } }
            }
        }
    }

    /** Filtered snapshot of the bundled library for the Library browser. */
    suspend fun library(mode: ContentMode, categories: Set<String>): List<Quote> {
        repository.ensureLoaded()
        return withContext(Dispatchers.Default) {
            repository.all().filter { q ->
                val modeOk = when (mode) {
                    ContentMode.QUOTES -> q.kind == ContentKind.QUOTE
                    ContentMode.HADITHS -> q.kind == ContentKind.HADITH
                    ContentMode.BOTH -> true
                }
                val cats = if (categories.isEmpty()) null else categories
                modeOk && (cats == null || q.categories.any { it in cats })
            }
        }
    }

    fun assignFavorite(id: String, collection: String) =
        favoritesRepository.assign(id, collection)

    fun createCollection(name: String): Boolean =
        favoritesRepository.createCollection(name)

    fun renameCollection(from: String, to: String): Boolean =
        favoritesRepository.renameCollection(from, to)

    fun deleteCollection(name: String) = favoritesRepository.deleteCollection(name)

    fun toggleFavorite(id: String): Boolean {
        val saved = favoritesRepository.toggle(id)
        WidgetUpdater.updateAll(app)
        return saved
    }

    fun removeFavorite(id: String) {
        favoritesRepository.remove(id)
        WidgetUpdater.updateAll(app)
    }

    fun savedQuotes(): List<Quote> =
        repository.byIds(favoriteIds.value, journalRepository.quotes())

    fun setContentMode(mode: ContentMode) {
        val previousMode = settings.value.contentMode
        val allowed = QuoteCategories.forMode(mode).toSet()
        val filtered = settings.value.selectedCategories.intersect(allowed)
        // Leaving hadith-only mode restores Stoic; the old selection was
        // narrowed when the mode switch removed it.
        val next = if (previousMode == ContentMode.HADITHS && mode != ContentMode.HADITHS) {
            filtered + QuoteCategories.STOIC
        } else {
            filtered
        }
        settingsRepository.setSelectedCategories(next.ifEmpty { allowed })
        settingsRepository.setContentMode(mode)
        refreshIfNeeded()
    }

    fun setCategories(categories: Set<String>) {
        settingsRepository.setSelectedCategories(categories)
        refreshIfNeeded()
    }

    fun toggleCategory(category: String) {
        val selected = settings.value.selectedCategories
        val updated = if (category in selected) {
            if (selected.size == 1) return
            selected - category
        } else {
            selected + category
        }
        setCategories(updated)
    }

    fun selectAllCategories() {
        setCategories(QuoteCategories.forMode(settings.value.contentMode).toSet())
    }

    fun refreshWidget() {
        WidgetUpdater.updateAll(app)
    }

    fun resetSettings() {
        settingsRepository.reset()
        refreshIfNeeded()
    }

    private fun refreshIfNeeded() {
        val current = _quote.value
        if (current == null || !repository.isAllowed(
                current,
                settings.value.selectedCategories,
                settings.value.contentMode,
                includePersonal = settings.value.journalInRotation,
            )
        ) {
            nextQuote()
        }
    }
}
