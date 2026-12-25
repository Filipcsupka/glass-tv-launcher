package com.filip.glass.ui.sheets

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
import androidx.compose.ui.unit.dp
import com.filip.glass.HomeModel
import com.filip.glass.WeatherApi
import com.filip.glass.ui.kit.Glyph
import com.filip.glass.ui.kit.Icon
import com.filip.glass.ui.kit.Surface
import com.filip.glass.ui.kit.TextChip
import com.filip.glass.ui.kit.Sheet
import com.filip.glass.ui.kit.Txt
import com.filip.glass.ui.kit.weatherGlyph
import com.filip.glass.ui.theme.LocalTheme
import com.filip.glass.weatherText

private fun clock(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)

@Composable
fun WeatherSheet(model: HomeModel) {
    val theme = LocalTheme.current
    val colors = theme.colors
    val type = theme.type
    val close = remember { FocusRequester() }
    val weather = model.weather
    Sheet(WeatherApi.CITY, "weather/${WeatherApi.CITY.lowercase()}", Modifier.width(640.dp)) {
        if (weather == null) {
            Txt(theme.text("No forecast yet"), type.body, color = colors.muted)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(weatherGlyph(weather.code, weather.day), colors.text, size = 64.dp)
                Spacer(Modifier.width(20.dp))
                Txt("${weather.temp}°", type.giant.copy(fontSize = type.display.fontSize * 1.5f, lineHeight = type.display.lineHeight * 1.5f))
                Spacer(Modifier.width(24.dp))
                Column {
                    Txt(theme.text(weatherText(weather.code)), type.headline)
                    Txt(
                        theme.text("High ${weather.max}° · Low ${weather.min}°"),
                        type.body,
                        color = colors.muted,
                    )
                    Txt(
                        theme.text("Sunrise ${clock(weather.sunrise)} · Sunset ${clock(weather.sunset)}"),
                        type.body,
                        color = colors.faint,
                    )
                }
            }
            Spacer(Modifier.height(22.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                weather.hours.forEach { hour ->
                    Surface(Modifier.weight(1f)) {
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Txt("${hour.label}:00", type.label, color = colors.muted)
                            Icon(weatherGlyph(hour.code, hour.day), colors.text, size = 24.dp)
                            Txt("${hour.temp}°", type.title)
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            weather.days.forEach { day ->
                Row(Modifier.fillMaxWidth().height(34.dp), verticalAlignment = Alignment.CenterVertically) {
                    Txt(theme.text(day.label), type.title, Modifier.width(72.dp))
                    Icon(weatherGlyph(day.code, true), colors.text, size = 22.dp)
                    Spacer(Modifier.width(14.dp))
                    Txt(theme.text(weatherText(day.code)), type.body, Modifier.weight(1f), color = colors.muted)
                    Txt("${day.max}°", type.title)
                    Txt("  ${day.min}°", type.title, color = colors.faint)
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextChip("Close", { model.sheet = null }, Modifier.focusRequester(close), glyph = Glyph.Close)
            Spacer(Modifier.width(18.dp))
            Txt(theme.text("Weather by Open-Meteo.com"), type.label, color = colors.faint)
        }
    }
    FocusOnOpen(close)
}
