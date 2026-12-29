package com.stoicdaily.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

/**
 * Offline backup of the things the reader created: journal entries and saved
 * reflections with their collections. The bundled library is not exported
 * because it ships with the app. Restores merge instead of replacing, so an
 * old backup can never delete newer writing.
 */
object BackupManager {

    const val MIME_TYPE = "application/json"
    private const val FORMAT_VERSION = 1
    private const val APP_TAG = "stoicdaily"
    private const val MAX_DOCUMENT_CHARS = 5_000_000

    data class RestoreSummary(
        val journalAdded: Int,
        val favoritesAdded: Int,
        val collectionsAdded: Int,
    ) {
        val totalAdded: Int get() = journalAdded + favoritesAdded
    }

    fun export(context: Context): String {
        val journal = JournalRepository.getInstance(context).entries.value
        val favorites = FavoritesRepository.getInstance(context)
        val root = JSONObject()
            .put("app", APP_TAG)
            .put("format", FORMAT_VERSION)
            .put("exportedAt", Instant.now().toString())
            .put(
                "journal",
                JSONArray().apply {
                    journal.forEach { entry ->
                        put(
                            JSONObject()
                                .put("id", entry.id)
                                .put("text", entry.text)
                                .put("author", entry.author)
                                .put("createdAt", entry.createdAt),
                        )
                    }
                },
            )
            .put(
                "favorites",
                JSONObject()
                    .put(
                        "assignments",
                        JSONObject().apply {
                            favorites.assignments.value.forEach { (id, collection) ->
                                put(id, collection)
                            }
                        },
                    )
                    .put(
                        "collections",
                        JSONArray().apply {
                            favorites.customCollections.value.forEach { put(it) }
                        },
                    ),
            )
        return root.toString(2)
    }

    /**
     * @throws IllegalArgumentException when the document is not a Stoic Daily
     * backup, so the UI can show a precise message.
     */
    fun restore(context: Context, json: String): RestoreSummary {
        if (json.length > MAX_DOCUMENT_CHARS) {
            throw IllegalArgumentException("That backup file is too large.")
        }
        val root = runCatching { JSONObject(json) }.getOrElse {
            throw IllegalArgumentException("That file is not valid JSON.")
        }
        if (root.optString("app") != APP_TAG) {
            throw IllegalArgumentException("That file is not a Stoic Daily backup.")
        }
        if (root.optInt("format", 0) > FORMAT_VERSION) {
            throw IllegalArgumentException("This backup was made by a newer app version.")
        }

        val journal = buildList {
            val array = root.optJSONArray("journal") ?: JSONArray()
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val id = item.optString("id")
                val text = item.optString("text")
                if (id.isBlank() || text.isBlank()) continue
                add(
                    JournalEntry(
                        id = id,
                        text = text,
                        author = item.optString("author"),
                        createdAt = item.optLong("createdAt", 0L),
                    ),
                )
            }
        }

        val favorites = root.optJSONObject("favorites")
        val assignments = LinkedHashMap<String, String>()
        favorites?.optJSONObject("assignments")?.let { objectJson ->
            val keys = objectJson.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                if (id.isNotBlank()) assignments[id] = objectJson.optString(id)
            }
        }
        val collections = buildList {
            val array = favorites?.optJSONArray("collections") ?: JSONArray()
            for (index in 0 until array.length()) {
                val name = array.optString(index)
                if (name.isNotBlank()) add(name)
            }
        }

        val journalRepository = JournalRepository.getInstance(context)
        val favoritesRepository = FavoritesRepository.getInstance(context)
        val collectionsBefore = favoritesRepository.customCollections.value.size
        val journalAdded = journalRepository.importEntries(journal)
        val favoritesAdded = favoritesRepository.importData(assignments, collections)
        val collectionsAdded = favoritesRepository.customCollections.value.size - collectionsBefore
        return RestoreSummary(journalAdded, favoritesAdded, collectionsAdded)
    }
}
