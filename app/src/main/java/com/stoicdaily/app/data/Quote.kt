package com.stoicdaily.app.data

enum class ContentKind { QUOTE, HADITH }

enum class ContentMode(val id: String, val displayName: String) {
    BOTH("both", "Quotes & Hadiths"),
    QUOTES("quotes", "Quotes only"),
    HADITHS("hadiths", "Hadiths only");

    companion object {
        fun fromId(id: String?): ContentMode = values().firstOrNull { it.id == id } ?: BOTH
    }
}

/**
 * A single offline reflection. [kind] separates famous quotations from the
 * translated hadith library.
 */
data class Quote(
    val id: String,
    val text: String,
    val author: String,
    val categories: List<String>,
    val source: String = "",
    val kind: ContentKind = ContentKind.QUOTE,
    val featured: Boolean = true,
    val personal: Boolean = false,
) {
    val primaryCategory: String
        get() = categories.firstOrNull() ?: QuoteCategories.WISDOM

    fun matches(selected: Set<String>): Boolean =
        selected.isEmpty() || categories.any { it in selected }
}
