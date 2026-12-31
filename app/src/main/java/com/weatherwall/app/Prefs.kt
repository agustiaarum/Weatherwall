package com.weatherwall.app

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    const val NAME = "weatherwall_prefs"
    const val KEY_URLS = "urls"
    const val KEY_INDEX = "current_index"
    const val KEY_SWITCH_ON_UNLOCK = "switch_on_unlock"
    const val KEY_INTERACTIVE = "interactive"

    val DEFAULT_URLS = listOf(
        "https://earth.nullschool.net/#current/wind/surface/level/orthographic=-63.5,44.6,900",
        "https://earth.nullschool.net/#current/ocean/surface/currents/orthographic=-63.5,44.6,900",
        "https://earth.nullschool.net/#current/wind/isobaric/850hPa/overlay=total_precipitable_water/orthographic=-63.5,44.6,900",
        "https://www.windy.com/?44.648,-63.575,5"
    )

    fun get(context: Context): SharedPreferences =
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun getUrls(context: Context): List<String> {
        val raw = get(context).getString(KEY_URLS, null)
        if (raw.isNullOrBlank()) return DEFAULT_URLS
        val list = raw.lines().map { it.trim() }.filter { it.startsWith("http") }
        return list.ifEmpty { DEFAULT_URLS }
    }
}
