package io.github.glasstv.ui.sheets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.glasstv.Day
import io.github.glasstv.Hour
import io.github.glasstv.HomeModel
import io.github.glasstv.Weather
import io.github.glasstv.WeatherApi
import io.github.glasstv.ui.kit.Glyph
import io.github.glasstv.ui.kit.Icon
import io.github.glasstv.ui.kit.Sheet
import io.github.glasstv.ui.kit.Surface
import io.github.glasstv.ui.kit.TextChip
import io.github.glasstv.ui.kit.Txt
import io.github.glasstv.ui.kit.weatherGlyph
import io.github.glasstv.ui.theme.LocalTheme
import io.github.glasstv.weatherText
import java.util.Locale

private fun clock(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)

private fun millimetres(value: Double): String = String.format(Locale.US, "%.1f mm", value)

@Composable
fun WeatherSheet(model: HomeModel) {
    val theme = LocalTheme.current
    val colors = theme.colors
    val type = theme.type
    val close = remember { FocusRequester() }
    val weather = model.weather
    Sheet(WeatherApi.CITY, "weather/${WeatherApi.CITY.lowercase()}", Modifier.width(900.dp)) {
        if (weather == null) {
            Txt(theme.text("No forecast yet"), type.body, color = colors.muted)
        } else {
            Row {
                Column(Modifier.weight(0.44f)) {
                    Now(weather)
                    Spacer(Modifier.height(18.dp))
                    val rainy = weather.hours.any { it.rain > 0 }
                    weather.hours.chunked(6).forEach { hours ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            hours.forEach { HourCell(it, rainy, Modifier.weight(1f)) }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
                Spacer(Modifier.width(32.dp))
                Column(Modifier.weight(0.56f)) {
                    val low = weather.days.minOfOrNull { it.min } ?: 0
                    val high = weather.days.maxOfOrNull { it.max } ?: 0
                    weather.days.forEach { DayRow(it, low, high) }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextChip("Close", { model.sheet = null }, Modifier.focusRequester(close), glyph = Glyph.Close)
            Spacer(Modifier.width(18.dp))
            Txt(theme.text("Weather by Open-Meteo.com"), type.label, color = colors.faint)
        }
    }
    FocusOnOpen(close)
}

@Composable
private fun Now(weather: Weather) {
    val theme = LocalTheme.current
    val colors = theme.colors
    val type = theme.type
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(weatherGlyph(weather.code, weather.day), colors.text, size = 56.dp)
        Spacer(Modifier.width(16.dp))
        Txt("${weather.temp}°", type.giant.copy(fontSize = type.display.fontSize * 1.4f, lineHeight = type.display.lineHeight * 1.4f))
        Spacer(Modifier.width(18.dp))
        Column {
            Txt(theme.text(weatherText(weather.code)), type.headline)
            Txt(theme.text("High ${weather.max}° · Low ${weather.min}°"), type.body, color = colors.muted)
        }
    }
    Spacer(Modifier.height(10.dp))
    Txt(
        theme.text("Feels like ${weather.feels}° · Humidity ${weather.humidity}% · Wind ${weather.wind} km/h"),
        type.body,
        color = colors.muted,
    )
    Txt(
        theme.text("Sunrise ${clock(weather.sunrise)} · Sunset ${clock(weather.sunset)}"),
        type.body,
        color = colors.faint,
    )
}

@Composable
private fun HourCell(hour: Hour, rainy: Boolean, modifier: Modifier) {
    val theme = LocalTheme.current
    val colors = theme.colors
    val type = theme.type
    Surface(modifier) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Txt("${hour.label}:00", type.label, color = colors.muted)
            Icon(weatherGlyph(hour.code, hour.day), colors.text, size = 20.dp)
            Txt("${hour.temp}°", type.title)
            if (rainy) Txt(if (hour.rain > 0) "${hour.rain}%" else " ", type.label, color = colors.accent)
        }
    }
}

@Composable
private fun DayRow(day: Day, low: Int, high: Int) {
    val theme = LocalTheme.current
    val colors = theme.colors
    val type = theme.type
    Row(Modifier.fillMaxWidth().height(42.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt(theme.text(day.label), type.title, Modifier.width(70.dp))
        Icon(weatherGlyph(day.code, true), colors.text, size = 22.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.width(128.dp)) {
            Txt(theme.text(weatherText(day.code)), type.label, color = colors.muted, maxLines = 1)
            val rain = if (day.rain > 0) "${day.rain}%" + if (day.rainSum >= 0.1) " · ${millimetres(day.rainSum)}" else "" else ""
            if (rain.isNotEmpty()) Txt(rain, type.label, color = colors.accent, maxLines = 1)
        }
        Txt("${day.wind} km/h", type.label, Modifier.width(72.dp), color = colors.faint)
        Txt("${day.min}°", type.title, Modifier.width(40.dp), color = colors.faint, align = TextAlign.End)
        TemperatureBar(day, low, high, Modifier.weight(1f).padding(horizontal = 10.dp))
        Txt("${day.max}°", type.title, Modifier.width(40.dp))
    }
}

@Composable
private fun TemperatureBar(day: Day, low: Int, high: Int, modifier: Modifier) {
    val colors = LocalTheme.current.colors
    val span = (high - low).coerceAtLeast(1).toFloat()
    Canvas(modifier.height(6.dp)) {
        val radius = CornerRadius(size.height / 2f)
        drawRoundRect(colors.outline, cornerRadius = radius)
        val start = size.width * (day.min - low) / span
        val end = (size.width * (day.max - low) / span).coerceAtLeast(start + size.height)
        drawRoundRect(colors.accent, topLeft = Offset(start, 0f), size = Size(end - start, size.height), cornerRadius = radius)
    }
}
