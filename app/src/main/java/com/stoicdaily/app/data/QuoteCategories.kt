package com.stoicdaily.app.data

/**
 * Category ids must match the strings in assets/quotes.json and hadiths.json.
 * Fifteen categories, ordered for the home screen and settings grid.
 */
object QuoteCategories {
    const val STOIC = "STOIC"
    const val MOTIVATION = "MOTIVATION"
    const val FOCUS = "FOCUS"
    const val LEARN = "LEARN"
    const val COURAGE = "COURAGE"
    const val SUCCESS = "SUCCESS"
    const val HAPPINESS = "HAPPINESS"
    const val WISDOM = "WISDOM"
    const val SADNESS = "SADNESS"
    const val TAWAKKUL = "TAWAKKUL"
    const val PATIENCE = "PATIENCE"
    const val GRATITUDE = "GRATITUDE"
    const val HOPE = "HOPE"
    const val FAITH = "FAITH"
    const val KINDNESS = "KINDNESS"

    /** Journal-only tag. It is intentionally absent from [all] and [forMode]. */
    const val PERSONAL = "PERSONAL"

    val all = listOf(
        STOIC,
        MOTIVATION,
        FOCUS,
        LEARN,
        COURAGE,
        SUCCESS,
        HAPPINESS,
        WISDOM,
        SADNESS,
        TAWAKKUL,
        PATIENCE,
        GRATITUDE,
        HOPE,
        FAITH,
        KINDNESS,
    )

    fun displayName(id: String): String = when (id) {
        STOIC -> "Stoic"
        MOTIVATION -> "Motivation"
        FOCUS -> "Focus & Discipline"
        LEARN -> "Learn Something New"
        COURAGE -> "Courage"
        SUCCESS -> "Success"
        HAPPINESS -> "Happiness"
        WISDOM -> "Wisdom"
        SADNESS -> "Sadness & Healing"
        TAWAKKUL -> "Tawakkul"
        PATIENCE -> "Patience & Sabr"
        GRATITUDE -> "Gratitude"
        HOPE -> "Hope & Mercy"
        FAITH -> "Faith"
        KINDNESS -> "Kindness"
        PERSONAL -> "Personal journal"
        else -> id.lowercase().replaceFirstChar { it.uppercase() }
    }

    fun shortName(id: String): String = when (id) {
        FOCUS -> "Focus"
        LEARN -> "Learn"
        SADNESS -> "Healing"
        PATIENCE -> "Patience"
        GRATITUDE -> "Gratitude"
        HOPE -> "Hope"
        FAITH -> "Faith"
        KINDNESS -> "Kindness"
        PERSONAL -> "Journal"
        else -> displayName(id)
    }

    fun description(id: String): String = when (id) {
        STOIC -> "Marcus Aurelius, Seneca, Epictetus"
        MOTIVATION -> "Momentum, purpose and action"
        FOCUS -> "Habits, attention and self-mastery"
        LEARN -> "Curiosity, books, science and ideas"
        COURAGE -> "Fear, resilience and rising again"
        SUCCESS -> "Excellence, leadership and craft"
        HAPPINESS -> "Calm, joy and contentment"
        WISDOM -> "Life, character and perspective"
        SADNESS -> "Grief, loss, comfort and healing"
        TAWAKKUL -> "Trust, surrender and divine will"
        PATIENCE -> "Sabr, endurance and steadfastness"
        GRATITUDE -> "Shukr, blessings and thankfulness"
        HOPE -> "Mercy, forgiveness and new beginnings"
        FAITH -> "Belief, prayer and the inner life"
        KINDNESS -> "Compassion, charity and good character"
        PERSONAL -> "Your own words, kept for reflection"
        else -> ""
    }

    fun forMode(mode: ContentMode): List<String> = when (mode) {
        ContentMode.QUOTES, ContentMode.BOTH -> all
        ContentMode.HADITHS -> all.filter { it != STOIC }
    }
}
