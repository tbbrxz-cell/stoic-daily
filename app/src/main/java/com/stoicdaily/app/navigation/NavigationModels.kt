package com.stoicdaily.app.navigation

import com.stoicdaily.app.data.Quote

enum class Screen {
    HOME,
    LIBRARY_QUOTES,
    LIBRARY_HADITHS,
    SAVED,
    JOURNAL,
    SEARCH,
    WALLPAPER_STUDIO,
    WIDGET_STUDIO,
    SETTINGS,
    ABOUT
}

typealias NavCallback = (Screen, Quote?) -> Unit