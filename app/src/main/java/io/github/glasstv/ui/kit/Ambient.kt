package io.github.glasstv.ui.kit

import android.os.Build
import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.glasstv.Weather
import io.github.glasstv.WeatherApi
import io.github.glasstv.ui.theme.AmbientStyle
import io.github.glasstv.ui.theme.LocalTheme
import io.github.glasstv.weatherText
import java.time.format.DateTimeFormatter
import java.util.Locale

private val longDate = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH)

private val logo = """
        /\
       /  \
      /    \
     /  /\  \
    /  /  \  \
   /  /    \  \
  /__/      \__\
""".trim('\n')

@Composable
fun Ambient(weather: Weather?, pinned: Int, installed: Int, modifier: Modifier = Modifier) {
    val theme = LocalTheme.current
    val colors = theme.colors
    val now by rememberNow()
    when (theme.ambient) {
        AmbientStyle.Clock -> Column(modifier) {
            Txt(clockText(now), theme.type.giant)
            Txt(now.format(longDate), theme.type.headline.copy(fontWeight = FontWeight.Normal), color = colors.muted)
            if (weather != null) {
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(weatherGlyph(weather.code, weather.day), colors.text, size = 22.dp)
                    Spacer(Modifier.width(10.dp))
                    Txt(
                        "${weather.temp}° ${weatherText(weather.code)} · H ${weather.max}° L ${weather.min}° · ${WeatherApi.CITY}",
                        theme.type.body,
                        color = colors.muted,
                    )
                }
            }
        }
        AmbientStyle.Fetch -> Row(modifier, verticalAlignment = Alignment.Bottom) {
            Txt(logo, theme.type.label, color = colors.accent, maxLines = 8)
            Spacer(Modifier.width(28.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row {
                    Txt("glass", theme.type.title, color = colors.accent)
                    Txt("@", theme.type.title, color = colors.faint)
                    Txt("tv", theme.type.title, color = colors.accent)
                }
                FetchLine("os", "android ${Build.VERSION.RELEASE} tv")
                FetchLine("host", Build.MODEL.lowercase())
                FetchLine("kernel", System.getProperty("os.version").orEmpty().substringBefore('-'))
                FetchLine("uptime", uptime())
                FetchLine("time", "${now.format(longDate).lowercase()} ${clockText(now)}")
                FetchLine("pkgs", "$pinned pinned, $installed installed")
                if (weather != null) {
                    FetchLine("weather", "${weather.temp}° ${weatherText(weather.code).lowercase()}, ${WeatherApi.CITY.lowercase()}")
                }
                Row(Modifier.padding(top = 6.dp)) {
                    colors.spectrum.forEach { tone ->
                        Box(Modifier.size(22.dp, 12.dp).drawBehind { drawRect(tone) })
                    }
                }
            }
        }
    }
}

@Composable
private fun FetchLine(name: String, value: String) {
    val theme = LocalTheme.current
    Row {
        Txt(name.padEnd(9), theme.type.label, color = theme.colors.accent)
        Txt(value, theme.type.label, color = theme.colors.text)
    }
}

private fun uptime(): String {
    val minutes = SystemClock.elapsedRealtime() / 60_000L
    val days = minutes / 1440
    val hours = minutes % 1440 / 60
    return buildString {
        if (days > 0) append("${days}d ")
        if (days > 0 || hours > 0) append("${hours}h ")
        append("${minutes % 60}m")
    }
}
