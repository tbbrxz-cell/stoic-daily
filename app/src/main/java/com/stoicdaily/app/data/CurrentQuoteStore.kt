package com.stoicdaily.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Small persistent cache so the widget and notification can render the current
 * quote without loading and parsing the full asset library.
 *
 * [changes] lets a live reading screen follow rotations triggered by the widget,
 * a notification action or an alarm without polling the preferences file.
 */
class CurrentQuoteStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(quote: Quote) {
        prefs.edit()
            .putString(KEY_ID, quote.id)
            .putString(KEY_TEXT, quote.text)
            .putString(KEY_AUTHOR, quote.author)
            .putString(KEY_CATEGORIES, quote.categories.joinToString("|"))
            .putString(KEY_SOURCE, quote.source)
            .putString(KEY_KIND, quote.kind.name)
            .putBoolean(KEY_PERSONAL, quote.personal)
            .apply()
        _changes.value = quote
    }

    fun load(): Quote? {
        val id = prefs.getString(KEY_ID, null) ?: return null
        val text = prefs.getString(KEY_TEXT, null) ?: return null
        val author = prefs.getString(KEY_AUTHOR, null) ?: return null
        val categories = prefs.getString(KEY_CATEGORIES, null)
            ?.split("|")
            ?.filter { it.isNotBlank() }
            ?.ifEmpty { listOf(QuoteCategories.WISDOM) }
            ?: listOf(QuoteCategories.WISDOM)
        return Quote(
            id = id,
            text = text,
            author = author,
            categories = categories,
            source = prefs.getString(KEY_SOURCE, "").orEmpty(),
            kind = runCatching {
                ContentKind.valueOf(prefs.getString(KEY_KIND, null) ?: ContentKind.QUOTE.name)
            }.getOrDefault(ContentKind.QUOTE),
            personal = prefs.getBoolean(KEY_PERSONAL, false),
        )
    }

    fun clear() {
        prefs.edit().clear().apply()
        _changes.value = null
    }

    companion object {
        private val _changes = MutableStateFlow<Quote?>(null)

        /** Last quote written in this process, for the reading screen. */
        val changes: StateFlow<Quote?> = _changes.asStateFlow()

        private const val PREFS_NAME = "current_quote"
        private const val KEY_ID = "id"
        private const val KEY_TEXT = "text"
        private const val KEY_AUTHOR = "author"
        private const val KEY_CATEGORIES = "categories"
        private const val KEY_SOURCE = "source"
        private const val KEY_KIND = "kind"
        private const val KEY_PERSONAL = "personal"
    }
}
