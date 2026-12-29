package com.stoicdaily.app.widget

/**
 * Three widget compositions. Classic is the full editorial card, Editorial
 * centres the reflection, and Minimal keeps only the words and attribution.
 */
enum class WidgetLayout(
    val id: String,
    val displayName: String,
    val description: String,
) {
    CLASSIC(
        id = "classic",
        displayName = "Classic",
        description = "Label, ornament and full attribution",
    ),
    EDITORIAL(
        id = "editorial",
        displayName = "Editorial",
        description = "Centred words with a larger quote mark",
    ),
    MINIMAL(
        id = "minimal",
        displayName = "Minimal",
        description = "Just the reflection and its author",
    );

    companion object {
        fun fromId(id: String?): WidgetLayout =
            values().firstOrNull { it.id == id } ?: CLASSIC
    }
}
