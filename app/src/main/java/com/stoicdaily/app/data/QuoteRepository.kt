package com.stoicdaily.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Loads and caches both bundled libraries: curated quotations and authentic,
 * reflective hadiths. Filtering happens in memory.
 */
class QuoteRepository private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val loadMutex = Mutex()

    @Volatile
    private var library: List<Quote>? = null

    suspend fun ensureLoaded() {
        if (library != null) return
        loadMutex.withLock {
            if (library != null) return@withLock
            library = withContext(Dispatchers.IO) {
                parseAsset("quotes.json", ContentKind.QUOTE) +
                    parseAsset("hadiths.json", ContentKind.HADITH)
            }
        }
    }

    fun all(): List<Quote> = library.orEmpty()

    fun byIds(ids: Set<String>, extras: List<Quote> = emptyList()): List<Quote> {
        if (ids.isEmpty()) return emptyList()
        return (all() + extras).distinctBy { it.id }.filter { it.id in ids }
    }

    /**
     * Free-text search across the bundled library and the reader's journal.
     * Results are ranked by where the match lands (text, then author, then
     * source) so an exact phrase floats above an incidental attribution hit.
     */
    fun search(
        query: String,
        mode: ContentMode,
        personalQuotes: List<Quote> = emptyList(),
        includePersonal: Boolean = true,
        limit: Int = 120,
    ): List<Quote> {
        val needle = query.trim()
        if (needle.isEmpty()) return emptyList()
        val pool = all() + if (includePersonal && mode != ContentMode.HADITHS) {
            personalQuotes
        } else {
            emptyList()
        }
        return pool.asSequence()
            .filter { isAllowed(it, emptySet(), mode, includePersonal) }
            .mapNotNull { quote ->
                val textHit = quote.text.contains(needle, ignoreCase = true)
                val authorHit = quote.author.contains(needle, ignoreCase = true)
                val sourceHit = quote.source.contains(needle, ignoreCase = true)
                if (!textHit && !authorHit && !sourceHit) return@mapNotNull null
                val score = when {
                    textHit -> 0
                    authorHit -> 1
                    else -> 2
                }
                score to quote
            }
            .sortedWith(
                compareBy<Pair<Int, Quote>> { it.first }
                    .thenByDescending { it.second.featured }
                    .thenBy { it.second.text.length },
            )
            .map { it.second }
            .take(limit)
            .toList()
    }

    fun count(): Int = library?.size ?: 0

    fun quotesCount(): Int = library?.count { it.kind == ContentKind.QUOTE } ?: 0

    fun hadithsCount(): Int = library?.count { it.kind == ContentKind.HADITH } ?: 0

    fun isAllowed(
        quote: Quote,
        categories: Set<String>,
        mode: ContentMode,
        includePersonal: Boolean = true,
    ): Boolean {
        if (quote.personal) {
            return includePersonal && mode != ContentMode.HADITHS
        }
        val kindOk = when (mode) {
            ContentMode.BOTH -> true
            ContentMode.QUOTES -> quote.kind == ContentKind.QUOTE
            ContentMode.HADITHS -> quote.kind == ContentKind.HADITH
        }
        return kindOk && quote.matches(categories)
    }

    fun randomQuote(
        categories: Set<String> = QuoteCategories.all.toSet(),
        mode: ContentMode = ContentMode.BOTH,
        excludeId: String? = null,
        personalQuotes: List<Quote> = emptyList(),
        includePersonal: Boolean = true,
    ): Quote? {
        val full = all()
        if (full.isEmpty() && personalQuotes.isEmpty()) return null

        val selected = categories.ifEmpty { QuoteCategories.all.toSet() }

        // The reader's own words are always welcome in the rotation when the
        // journal is enabled. They bypass category filters by design, and are
        // offered at a modest weight so the curated library still leads.
        val personalPool = if (includePersonal && mode != ContentMode.HADITHS) {
            personalQuotes.filter { it.id != excludeId }
        } else {
            emptyList()
        }
        if (personalPool.isNotEmpty() && kotlin.random.Random.nextInt(100) < 18) {
            return personalPool.random()
        }

        val allowedBase = full.filter { isAllowed(it, selected, mode, includePersonal = false) }
        if (allowedBase.isEmpty()) return personalPool.randomOrNull()

        // Every bundled narration is a reviewed daily reflection. The feature
        // filter stays as a safeguard in case future library additions mark
        // some entries as non-featured.
        val allowed = allowedBase.filter { it.featured }.ifEmpty { allowedBase }

        // Pick the content type first when both are allowed, then a category.
        // Only consider a kind that actually contains one of the selected
        // primary categories; otherwise a Stoic-only selection could fall
        // back to an unrelated hadith.
        val kindPool = if (mode == ContentMode.BOTH) {
            allowed.groupBy { it.kind }
                .values
                .filter { items -> items.any { it.primaryCategory in selected } }
                .randomOrNull()
                ?: allowed
        } else {
            allowed
        }
        val pools = kindPool.groupBy { it.primaryCategory }
        // Category-first keeps the smaller healing/sabr categories from being
        // drowned out by the very large faith and wisdom pools.
        val categoryPool = selected
            .mapNotNull { pools[it] }
            .filter { it.isNotEmpty() }
            .randomOrNull()
        val pool = categoryPool ?: kindPool

        val withoutCurrent = if (excludeId == null) {
            pool
        } else {
            pool.filterNot { it.id == excludeId }.ifEmpty { pool }
        }
        return withoutCurrent.randomOrNull()
    }

    private fun parseAsset(name: String, kind: ContentKind): List<Quote> {
        val json = appContext.assets.open(name).bufferedReader().use { it.readText() }
        val root = JSONObject(json)
        val key = if (kind == ContentKind.HADITH) "hadiths" else "quotes"
        val array = root.getJSONArray(key)
        val result = ArrayList<Quote>(array.length())
        for (index in 0 until array.length()) {
            val item = array.getJSONObject(index)
            val categoryArray = item.getJSONArray("categories")
            val categories = ArrayList<String>(categoryArray.length())
            for (categoryIndex in 0 until categoryArray.length()) {
                categories.add(categoryArray.getString(categoryIndex))
            }
            result.add(
                Quote(
                    id = item.getString("id"),
                    text = item.getString("text"),
                    author = item.optString(
                        "author",
                        if (kind == ContentKind.HADITH) "Prophet Muhammad ﷺ" else "",
                    ),
                    categories = categories,
                    source = item.optString("source"),
                    kind = kind,
                    featured = item.optBoolean("featured", true),
                ),
            )
        }
        return result
    }

    companion object {
        @Volatile
        private var instance: QuoteRepository? = null

        fun getInstance(context: Context): QuoteRepository {
            return instance ?: synchronized(this) {
                instance ?: QuoteRepository(context).also { instance = it }
            }
        }
    }
}
