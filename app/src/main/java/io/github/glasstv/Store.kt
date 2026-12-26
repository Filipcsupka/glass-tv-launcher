package io.github.glasstv

import android.content.Context

class Store(context: Context) {
    private val prefs = context.getSharedPreferences("glass", Context.MODE_PRIVATE)

    var pinned: List<String>?
        get() = prefs.getString(PINNED, null)?.split(SEPARATOR)?.filter { it.isNotEmpty() }
        set(value) = prefs.edit().putString(PINNED, value?.joinToString(SEPARATOR)).apply()

    var theme: String?
        get() = prefs.getString(THEME, null)
        set(value) = prefs.edit().putString(THEME, value).apply()

    var weatherJson: String?
        get() = prefs.getString(WEATHER_JSON, null)
        set(value) = prefs.edit().putString(WEATHER_JSON, value).apply()

    var releasesJson: String?
        get() = prefs.getString(RELEASES_JSON, null)
        set(value) = prefs.edit().putString(RELEASES_JSON, value).apply()

    var releasesProviders: Set<String>?
        get() = prefs.getString(RELEASES_PROVIDERS, null)?.split(SEPARATOR)?.filterTo(HashSet()) { it.isNotEmpty() }
        set(value) = prefs.edit().putString(RELEASES_PROVIDERS, value?.joinToString(SEPARATOR)).apply()

    var releasesTime: Long
        get() = prefs.getLong(RELEASES_TIME, 0L)
        set(value) = prefs.edit().putLong(RELEASES_TIME, value).apply()

    var weatherTime: Long
        get() = prefs.getLong(WEATHER_TIME, 0L)
        set(value) = prefs.edit().putLong(WEATHER_TIME, value).apply()

    var weatherSource: String?
        get() = prefs.getString(WEATHER_SOURCE, null)
        set(value) = prefs.edit().putString(WEATHER_SOURCE, value).apply()

    private companion object {
        const val SEPARATOR = "|"
        const val PINNED = "pinned"
        const val THEME = "theme"
        const val WEATHER_JSON = "weather_json"
        const val WEATHER_TIME = "weather_time"
        const val WEATHER_SOURCE = "weather_source"
        const val RELEASES_JSON = "releases_json"
        const val RELEASES_TIME = "releases_time"
        const val RELEASES_PROVIDERS = "releases_providers"
    }
}
