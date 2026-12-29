package com.stoicdaily.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * A personal reflection written by the reader. Entries are ordinary [Quote]
 * objects once converted, so the widget, notifications and poster renderer can
 * treat them exactly like the bundled library.
 */
data class JournalEntry(
    val id: String,
    val text: String,
    val author: String,
    val createdAt: Long,
) {
    fun toQuote(): Quote = Quote(
        id = id,
        text = text,
        author = author.ifBlank { "Your journal" },
        categories = listOf(QuoteCategories.PERSONAL),
        source = "Personal journal",
        kind = ContentKind.QUOTE,
        featured = true,
        personal = true,
    )
}

/**
 * Offline journal storage. A JSON array is kept in [android.content.SharedPreferences]
 * because the entries are small, fully editable and need to be available to the
 * widget process without loading the bundled library.
 */
class JournalRepository private constructor(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _entries = MutableStateFlow(read())
    val entries: StateFlow<List<JournalEntry>> = _entries.asStateFlow()

    fun quotes(): List<Quote> = _entries.value.map { it.toQuote() }

    fun byId(id: String): JournalEntry? = _entries.value.firstOrNull { it.id == id }

    fun add(text: String, author: String): JournalEntry? {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return null
        val entry = JournalEntry(
            id = "journal_${UUID.randomUUID()}",
            text = cleanText.take(MAX_TEXT_LENGTH),
            author = author.trim().take(MAX_AUTHOR_LENGTH),
            createdAt = System.currentTimeMillis(),
        )
        persist((listOf(entry) + _entries.value).sortedByDescending { it.createdAt })
        return entry
    }

    fun update(id: String, text: String, author: String): Boolean {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return false
        val current = _entries.value
        if (current.none { it.id == id }) return false
        val next = current.map { entry ->
            if (entry.id == id) {
                entry.copy(
                    text = cleanText.take(MAX_TEXT_LENGTH),
                    author = author.trim().take(MAX_AUTHOR_LENGTH),
                )
            } else {
                entry
            }
        }
        persist(next)
        return true
    }

    fun remove(id: String) {
        val current = _entries.value
        if (current.none { it.id == id }) return
        persist(current.filterNot { it.id == id })
    }

    /**
     * Merges entries from a backup. Existing ids win, so restoring an old
     * backup never overwrites newer writing. Returns the number added.
     */
    fun importEntries(incoming: List<JournalEntry>): Int {
        if (incoming.isEmpty()) return 0
        val current = _entries.value
        val existing = current.mapTo(HashSet()) { it.id }
        val fresh = incoming
            .asSequence()
            .filter { it.id.isNotBlank() && it.text.isNotBlank() && it.id !in existing }
            .distinctBy { it.id }
            .map {
                JournalEntry(
                    id = it.id,
                    text = it.text.trim().take(MAX_TEXT_LENGTH),
                    author = it.author.trim().take(MAX_AUTHOR_LENGTH),
                    createdAt = if (it.createdAt > 0L) it.createdAt else System.currentTimeMillis(),
                )
            }
            .toList()
        if (fresh.isEmpty()) return 0
        persist((current + fresh).sortedByDescending { it.createdAt })
        return fresh.size
    }

    private fun read(): List<JournalEntry> {
        val raw = prefs.getString(KEY_ENTRIES, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val id = item.optString("id")
                    if (id.isBlank()) continue
                    val text = item.optString("text").trim()
                    if (text.isEmpty()) continue
                    add(
                        JournalEntry(
                            id = id,
                            text = text.take(MAX_TEXT_LENGTH),
                            author = item.optString("author").trim().take(MAX_AUTHOR_LENGTH),
                            createdAt = item.optLong("createdAt", 0L),
                        ),
                    )
                }
            }.sortedByDescending { it.createdAt }
        }.getOrDefault(emptyList())
    }

    private fun persist(entries: List<JournalEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject()
                    .put("id", entry.id)
                    .put("text", entry.text)
                    .put("author", entry.author)
                    .put("createdAt", entry.createdAt),
            )
        }
        prefs.edit().putString(KEY_ENTRIES, array.toString()).apply()
        _entries.value = entries
    }

    companion object {
        const val MAX_TEXT_LENGTH = 280
        const val MAX_AUTHOR_LENGTH = 48

        private const val PREFS_NAME = "journal"
        private const val KEY_ENTRIES = "entries"

        @Volatile
        private var instance: JournalRepository? = null

        fun getInstance(context: Context): JournalRepository =
            instance ?: synchronized(this) {
                instance ?: JournalRepository(context).also { instance = it }
            }
    }
}
