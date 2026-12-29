package com.stoicdaily.app.widget

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import com.stoicdaily.app.R

/**
 * Eight nature and abstract palettes for the home-screen widget. The settings
 * screen previews the same palette.
 */
enum class WidgetTheme(
    val id: String,
    val displayName: String,
    @DrawableRes val backgroundRes: Int,
    @DrawableRes val buttonBackgroundRes: Int,
    @ColorRes val surfaceColorRes: Int,
    @ColorRes val quoteColorRes: Int,
    @ColorRes val authorColorRes: Int,
    @ColorRes val labelColorRes: Int,
    @ColorRes val categoryColorRes: Int,
    val isLight: Boolean,
) {
    MIDNIGHT(
        id = "midnight",
        displayName = "Midnight",
        backgroundRes = R.drawable.widget_bg_midnight,
        buttonBackgroundRes = R.drawable.widget_button_bg_dark,
        surfaceColorRes = R.color.widget_midnight_surface,
        quoteColorRes = R.color.widget_midnight_quote,
        authorColorRes = R.color.widget_midnight_author,
        labelColorRes = R.color.widget_midnight_label,
        categoryColorRes = R.color.widget_midnight_category,
        isLight = false,
    ),
    IVORY(
        id = "ivory",
        displayName = "Ivory",
        backgroundRes = R.drawable.widget_bg_ivory,
        buttonBackgroundRes = R.drawable.widget_button_bg_light,
        surfaceColorRes = R.color.widget_ivory_surface,
        quoteColorRes = R.color.widget_ivory_quote,
        authorColorRes = R.color.widget_ivory_author,
        labelColorRes = R.color.widget_ivory_label,
        categoryColorRes = R.color.widget_ivory_category,
        isLight = true,
    ),
    FOREST(
        id = "forest",
        displayName = "Forest",
        backgroundRes = R.drawable.widget_bg_forest,
        buttonBackgroundRes = R.drawable.widget_button_bg_dark,
        surfaceColorRes = R.color.widget_forest_surface,
        quoteColorRes = R.color.widget_forest_quote,
        authorColorRes = R.color.widget_forest_author,
        labelColorRes = R.color.widget_forest_label,
        categoryColorRes = R.color.widget_forest_category,
        isLight = false,
    ),
    SLATE(
        id = "slate",
        displayName = "Slate",
        backgroundRes = R.drawable.widget_bg_slate,
        buttonBackgroundRes = R.drawable.widget_button_bg_dark,
        surfaceColorRes = R.color.widget_slate_surface,
        quoteColorRes = R.color.widget_slate_quote,
        authorColorRes = R.color.widget_slate_author,
        labelColorRes = R.color.widget_slate_label,
        categoryColorRes = R.color.widget_slate_category,
        isLight = false,
    ),
    OCEAN(
        id = "ocean",
        displayName = "Ocean",
        backgroundRes = R.drawable.widget_bg_ocean,
        buttonBackgroundRes = R.drawable.widget_button_bg_dark,
        surfaceColorRes = R.color.widget_ocean_surface,
        quoteColorRes = R.color.widget_ocean_quote,
        authorColorRes = R.color.widget_ocean_author,
        labelColorRes = R.color.widget_ocean_label,
        categoryColorRes = R.color.widget_ocean_category,
        isLight = false,
    ),
    AURORA(
        id = "aurora",
        displayName = "Aurora",
        backgroundRes = R.drawable.widget_bg_aurora,
        buttonBackgroundRes = R.drawable.widget_button_bg_dark,
        surfaceColorRes = R.color.widget_aurora_surface,
        quoteColorRes = R.color.widget_aurora_quote,
        authorColorRes = R.color.widget_aurora_author,
        labelColorRes = R.color.widget_aurora_label,
        categoryColorRes = R.color.widget_aurora_category,
        isLight = false,
    ),
    DESERT(
        id = "desert",
        displayName = "Desert",
        backgroundRes = R.drawable.widget_bg_desert,
        buttonBackgroundRes = R.drawable.widget_button_bg_dark,
        surfaceColorRes = R.color.widget_desert_surface,
        quoteColorRes = R.color.widget_desert_quote,
        authorColorRes = R.color.widget_desert_author,
        labelColorRes = R.color.widget_desert_label,
        categoryColorRes = R.color.widget_desert_category,
        isLight = false,
    ),
    ROSE(
        id = "rose",
        displayName = "Rose",
        backgroundRes = R.drawable.widget_bg_rose,
        buttonBackgroundRes = R.drawable.widget_button_bg_dark,
        surfaceColorRes = R.color.widget_rose_surface,
        quoteColorRes = R.color.widget_rose_quote,
        authorColorRes = R.color.widget_rose_author,
        labelColorRes = R.color.widget_rose_label,
        categoryColorRes = R.color.widget_rose_category,
        isLight = false,
    );

    companion object {
        fun fromId(id: String?): WidgetTheme =
            values().firstOrNull { it.id == id } ?: MIDNIGHT
    }
}
