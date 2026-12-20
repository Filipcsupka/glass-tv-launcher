package com.filip.glass

import android.content.Context

enum class Layout(val title: String) {
    Spotlight("Spotlight"),
    Dashboard("Dashboard"),
    Minimal("Minimal"),
    Sidebar("Sidebar"),
}

enum class Effects(val title: String) {
    Full("Full"),
    Lite("Lite"),
    Off("Off"),
}

enum class WidgetSize(val title: String) {
    Large("Large"),
    Small("Small"),
    Off("Off"),
}

class Store(context: Context) {
    private val prefs = context.getSharedPreferences("glass", Context.MODE_PRIVATE)

    var pinned: List<String>?
        get() = prefs.getString(PINNED, null)?.split(SEPARATOR)?.filter { it.isNotEmpty() }
        set(value) = prefs.edit().putString(PINNED, value?.joinToString(SEPARATOR)).apply()

    var layout: Layout
        get() = enumOf(prefs.getString(LAYOUT, null), Layout.Spotlight)
        set(value) = prefs.edit().putString(LAYOUT, value.name).apply()

    var weatherSize: WidgetSize
        get() = enumOf(prefs.getString(WEATHER_SIZE, null), WidgetSize.Large)
        set(value) = prefs.edit().putString(WEATHER_SIZE, value.name).apply()

    var mediaSize: WidgetSize
        get() = enumOf(prefs.getString(MEDIA_SIZE, null), WidgetSize.Large)
        set(value) = prefs.edit().putString(MEDIA_SIZE, value.name).apply()

    var effects: Effects
        get() = enumOf(prefs.getString(EFFECTS, null), Effects.Full)
        set(value) = prefs.edit().putString(EFFECTS, value.name).apply()

    var theme: String?
        get() = prefs.getString(THEME, null)
        set(value) = prefs.edit().putString(THEME, value).apply()

    var weatherJson: String?
        get() = prefs.getString(WEATHER_JSON, null)
        set(value) = prefs.edit().putString(WEATHER_JSON, value).apply()

    var releasesJson: String?
        get() = prefs.getString(RELEASES_JSON, null)
        set(value) = prefs.edit().putString(RELEASES_JSON, value).apply()

    var releasesTime: Long
        get() = prefs.getLong(RELEASES_TIME, 0L)
        set(value) = prefs.edit().putLong(RELEASES_TIME, value).apply()

    var weatherTime: Long
        get() = prefs.getLong(WEATHER_TIME, 0L)
        set(value) = prefs.edit().putLong(WEATHER_TIME, value).apply()

    var weatherSource: String?
        get() = prefs.getString(WEATHER_SOURCE, null)
        set(value) = prefs.edit().putString(WEATHER_SOURCE, value).apply()

    private inline fun <reified T : Enum<T>> enumOf(name: String?, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: fallback

    private companion object {
        const val SEPARATOR = "|"
        const val PINNED = "pinned"
        const val LAYOUT = "layout"
        const val WEATHER_SIZE = "weather_size"
        const val MEDIA_SIZE = "media_size"
        const val THEME = "theme"
        const val EFFECTS = "effects"
        const val WEATHER_JSON = "weather_json"
        const val WEATHER_TIME = "weather_time"
        const val WEATHER_SOURCE = "weather_source"
        const val RELEASES_JSON = "releases_json"
        const val RELEASES_TIME = "releases_time"
    }
}
