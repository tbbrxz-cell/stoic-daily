package com.stoicdaily.app.data

import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Hijri date for the reading screen and widget. The device's system clock is
 * converted with the Umm al-Qura-based Hijrah chronology bundled in Android.
 */
object HijriDate {

    private val formatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)

    fun today(): String = runCatching {
        "${HijrahDate.now().format(formatter)} AH"
    }.getOrDefault("")

    fun shortToday(): String = today()
}
