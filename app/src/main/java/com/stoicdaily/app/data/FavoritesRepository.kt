package com.stoicdaily.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Offline saved reflections plus lightweight collections. Only ids and their
 * collection name are persisted; the text lives in the bundled library or in
 * the journal. The widget can read the id set without loading either library.
 */
class FavoritesRepository private constructor(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _assignments = MutableStateFlow<Map<String, String>>(emptyMap())
    val assignments: StateFlow<Map<String, String>> = _assignments.asStateFlow()

    private val _ids = MutableStateFlow<Set<String>>(emptySet())
    val ids: StateFlow<Set<String>> = _ids.asStateFlow()

    private val _customCollections = MutableStateFlow<List<String>>(emptyList())
    val customCollections: StateFlow<List<String>> = _customCollections.asStateFlow()

    init {
        val stored = readAssignments()
        val legacy = if (stored == null) {
            prefs.getStringSet(KEY_LEGACY_IDS, emptySet()).orEmpty().toSet()
        } else {
            emptySet()
        }
        val assignments = stored ?: legacy.associateWith { "" }
        val collections = readCustomCollections()
        apply(assignments, collections)
        if (stored == null && legacy.isNotEmpty()) {
            write(assignments, collections)
        }
    }

    fun isSaved(id: String): Boolean = id in _assignments.value

    fun collectionOf(id: String): String = _assignments.value[id].orEmpty()

    fun toggle(id: String): Boolean {
        val current = _assignments.value
        val nowSaved = id !in current
        val next = if (nowSaved) current + (id to "") else current - id
        apply(next, _customCollections.value)
        write(next, _customCollections.value)
        return nowSaved
    }

    fun remove(id: String) {
        if (id !in _assignments.value) return
        val next = _assignments.value - id
        apply(next, _customCollections.value)
        write(next, _customCollections.value)
    }

    /** Saves [id] if needed and moves it into [collection] (blank = uncategorized). */
    fun assign(id: String, collection: String) {
        val clean = normalize(collection)
        val existing = _customCollections.value.firstOrNull {
            it.equals(clean, ignoreCase = true)
        }
        val target = existing ?: clean
        if (target.isNotEmpty() && existing == null &&
            _customCollections.value.size >= MAX_COLLECTIONS
        ) {
            return
        }
        val next = _assignments.value + (id to target)
        val collections = if (target.isBlank() || existing != null) {
            _customCollections.value
        } else {
            _customCollections.value + target
        }.sortedWith(String.CASE_INSENSITIVE_ORDER)
        apply(next, collections)
        write(next, collections)
    }

    fun createCollection(name: String): Boolean {
        val clean = normalize(name)
        if (clean.isEmpty()) return false
        if (clean.equals(UNCATEGORIZED, ignoreCase = true)) return false
        if (_customCollections.value.any { it.equals(clean, ignoreCase = true) }) return false
        if (_customCollections.value.size >= MAX_COLLECTIONS) return false
        val collections = (_customCollections.value + clean)
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
        apply(_assignments.value, collections)
        write(_assignments.value, collections)
        return true
    }

    fun renameCollection(from: String, to: String): Boolean {
        val clean = normalize(to)
        if (clean.isEmpty() || from !in _customCollections.value) return false
        if (clean.equals(UNCATEGORIZED, ignoreCase = true)) return false
        // Allow recasing the same collection ("work" → "Work") but never
        // create a second entry that differs only by case.
        val clash = _customCollections.value.firstOrNull {
            it.equals(clean, ignoreCase = true)
        }
        if (clash != null && clash != from) return false

        val next = _assignments.value.mapValues { (_, value) ->
            if (value == from) clean else value
        }
        val collections = _customCollections.value.map { if (it == from) clean else it }
            .distinct()
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
        apply(next, collections)
        write(next, collections)
        return true
    }

    /** Removes the grouping, not the saved reflections inside it. */
    fun deleteCollection(name: String) {
        if (name !in _customCollections.value) return
        val next = _assignments.value.mapValues { (_, value) ->
            if (value == name) "" else value
        }
        val collections = _customCollections.value - name
        apply(next, collections)
        write(next, collections)
    }

    /**
     * Merges a backup without discarding anything saved since it was created.
     * Existing entries and collection assignments win; unknown collection names
     * are adopted up to the limit. Returns how many ids were newly saved.
     */
    fun importData(
        incomingAssignments: Map<String, String>,
        incomingCollections: List<String>,
    ): Int {
        if (incomingAssignments.isEmpty() && incomingCollections.isEmpty()) return 0

        val collections = LinkedHashSet(_customCollections.value)
        fun storedName(name: String): String? =
            collections.firstOrNull { it.equals(name, ignoreCase = true) }

        incomingCollections.forEach { raw ->
            val name = normalize(raw)
            if (name.isNotEmpty() &&
                !name.equals(UNCATEGORIZED, ignoreCase = true) &&
                storedName(name) == null &&
                collections.size < MAX_COLLECTIONS
            ) {
                collections.add(name)
            }
        }
        val next = LinkedHashMap(_assignments.value)
        var added = 0
        incomingAssignments.forEach { (id, rawCollection) ->
            if (id.isBlank()) return@forEach
            val requested = normalize(rawCollection)
            if (requested.isNotEmpty() &&
                !requested.equals(UNCATEGORIZED, ignoreCase = true) &&
                storedName(requested) == null &&
                collections.size < MAX_COLLECTIONS
            ) {
                collections.add(requested)
            }
            // Never create an orphan grouping when the collection limit is hit.
            val target = when {
                requested.isEmpty() || requested.equals(UNCATEGORIZED, ignoreCase = true) -> ""
                else -> storedName(requested).orEmpty()
            }
            val existing = next[id]
            if (existing == null) {
                added++
                next[id] = target
            } else if (existing.isBlank() && target.isNotBlank()) {
                next[id] = target
            }
        }
        val sorted = collections.sortedWith(String.CASE_INSENSITIVE_ORDER)
        apply(next, sorted)
        write(next, sorted)
        return added
    }

    private fun apply(assignments: Map<String, String>, collections: List<String>) {
        _assignments.value = assignments
        _ids.value = assignments.keys
        _customCollections.value = collections
    }

    private fun write(assignments: Map<String, String>, collections: List<String>) {
        val assignmentJson = JSONObject()
        assignments.forEach { (id, collection) ->
            if (collection.isNotBlank()) assignmentJson.put(id, collection)
            else assignmentJson.put(id, "")
        }
        val collectionJson = JSONArray().apply {
            collections.forEach { put(it) }
        }
        prefs.edit()
            .putString(KEY_ASSIGNMENTS, assignmentJson.toString())
            .putString(KEY_COLLECTIONS, collectionJson.toString())
            .remove(KEY_LEGACY_IDS)
            .apply()
    }

    /** Null means there is no assignment record yet, so legacy ids migrate. */
    private fun readAssignments(): Map<String, String>? {
        val raw = prefs.getString(KEY_ASSIGNMENTS, null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            buildMap {
                val keys = json.keys()
                while (keys.hasNext()) {
                    val id = keys.next()
                    put(id, json.optString(id))
                }
            }
        }.getOrElse { emptyMap() }
    }

    private fun readCustomCollections(): List<String> {
        val raw = prefs.getString(KEY_COLLECTIONS, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList<String> {
                for (index in 0 until array.length()) {
                    val name = normalize(array.optString(index))
                    if (name.isNotEmpty() && none { it.equals(name, ignoreCase = true) }) add(name)
                }
            }.sortedWith(String.CASE_INSENSITIVE_ORDER)
        }.getOrDefault(emptyList())
    }

    private fun normalize(name: String): String =
        name.trim()
            .replace(Regex("\\s+"), " ")
            .take(MAX_NAME_LENGTH)

    companion object {
        const val UNCATEGORIZED = "Uncategorized"
        const val MAX_COLLECTIONS = 24
        const val MAX_NAME_LENGTH = 28

        private const val PREFS_NAME = "favorites"
        private const val KEY_LEGACY_IDS = "ids"
        private const val KEY_ASSIGNMENTS = "assignments"
        private const val KEY_COLLECTIONS = "collections"

        @Volatile
        private var instance: FavoritesRepository? = null

        fun getInstance(context: Context): FavoritesRepository =
            instance ?: synchronized(this) {
                instance ?: FavoritesRepository(context).also { instance = it }
            }
    }
}
