package com.filip.glass

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

data class Hour(val label: String, val code: Int, val temp: Int, val day: Boolean)

data class Day(val label: String, val code: Int, val max: Int, val min: Int)

data class Weather(
    val temp: Int,
    val code: Int,
    val day: Boolean,
    val max: Int,
    val min: Int,
    val hours: List<Hour>,
    val days: List<Day>,
    val sunrise: Int,
    val sunset: Int,
)

object WeatherApi {
    const val CITY = "Košice"

    const val ENDPOINT = "https://api.open-meteo.com/v1/forecast" +
        "?latitude=48.7164&longitude=21.2611" +
        "&current=temperature_2m,weather_code,is_day" +
        "&hourly=temperature_2m,weather_code,is_day" +
        "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset" +
        "&timezone=auto&forecast_days=4&models=icon_seamless"

    fun fetch(): String? = runCatching {
        val connection = URL(ENDPOINT).openConnection() as HttpURLConnection
        connection.connectTimeout = 8000
        connection.readTimeout = 8000
        try {
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                connection.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    fun parse(json: String): Weather? = runCatching {
        val root = JSONObject(json)
        val current = root.getJSONObject("current")
        val hourly = root.getJSONObject("hourly")
        val daily = root.getJSONObject("daily")

        val now = current.getString("time").take(13)
        val hourTimes = hourly.getJSONArray("time")
        val hourTemps = hourly.getJSONArray("temperature_2m")
        val hourCodes = hourly.getJSONArray("weather_code")
        val hourDay = hourly.getJSONArray("is_day")
        val start = (0 until hourTimes.length()).firstOrNull { hourTimes.getString(it).take(13) >= now } ?: 0
        val hours = (start + 1..minOf(start + 6, hourTimes.length() - 1)).map { i ->
            Hour(
                label = hourTimes.getString(i).substring(11, 13),
                code = hourCodes.getInt(i),
                temp = hourTemps.rounded(i),
                day = hourDay.getInt(i) == 1,
            )
        }

        val dayTimes = daily.getJSONArray("time")
        val dayCodes = daily.getJSONArray("weather_code")
        val dayMax = daily.getJSONArray("temperature_2m_max")
        val dayMin = daily.getJSONArray("temperature_2m_min")
        val days = (1 until minOf(4, dayTimes.length())).map { i ->
            Day(
                label = LocalDate.parse(dayTimes.getString(i)).dayOfWeek
                    .getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                code = dayCodes.getInt(i),
                max = dayMax.rounded(i),
                min = dayMin.rounded(i),
            )
        }

        Weather(
            temp = current.getDouble("temperature_2m").roundToInt(),
            code = current.getInt("weather_code"),
            day = current.getInt("is_day") == 1,
            max = dayMax.rounded(0),
            min = dayMin.rounded(0),
            hours = hours,
            days = days,
            sunrise = minuteOfDay(daily.optJSONArray("sunrise")?.optString(0), 450),
            sunset = minuteOfDay(daily.optJSONArray("sunset")?.optString(0), 990),
        )
    }.getOrNull()

    private fun JSONArray.rounded(index: Int): Int = getDouble(index).roundToInt()

    private fun minuteOfDay(value: String?, fallback: Int): Int = runCatching {
        val time = value!!.substringAfter('T')
        time.substring(0, 2).toInt() * 60 + time.substring(3, 5).toInt()
    }.getOrDefault(fallback)
}

fun weatherSymbol(code: Int, day: Boolean = true): String = when (code) {
    0 -> if (day) "☀️" else "🌙"
    1, 2 -> if (day) "🌤️" else "☁️"
    3 -> "☁️"
    45, 48 -> "🌫️"
    in 51..57 -> "🌦️"
    in 61..67, in 80..82 -> "🌧️"
    in 71..77, 85, 86 -> "🌨️"
    in 95..99 -> "⛈️"
    else -> "☁️"
}

fun weatherText(code: Int): String = when (code) {
    0 -> "Clear"
    1, 2 -> "Partly cloudy"
    3 -> "Cloudy"
    45, 48 -> "Fog"
    in 51..57 -> "Drizzle"
    in 61..67 -> "Rain"
    in 71..77 -> "Snow"
    in 80..82 -> "Showers"
    85, 86 -> "Snow showers"
    in 95..99 -> "Thunderstorm"
    else -> "Cloudy"
}
