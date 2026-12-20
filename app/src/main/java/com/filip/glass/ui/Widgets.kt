package com.filip.glass.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.filip.glass.NowPlaying
import com.filip.glass.Privacy
import com.filip.glass.Weather
import com.filip.glass.WeatherApi
import com.filip.glass.WidgetSize
import com.filip.glass.weatherSymbol
import com.filip.glass.weatherText
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun Clock(modifier: Modifier = Modifier) {
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) { DateTimeFormatter.ofPattern("EEEE, d. MMMM", locale) }
    Column(modifier) {
        Label(now.format(timeFormat), 46.sp, weight = FontWeight.Light)
        Label(
            now.format(dateFormat).replaceFirstChar { it.titlecase(locale) },
            14.sp,
            color = Palette.muted,
        )
    }
}

@Composable
fun WeatherChip(weather: Weather?, modifier: Modifier = Modifier) {
    if (weather == null) return
    Row(
        modifier.glassPanel(PillShape).padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Label(weatherSymbol(weather.code, weather.day), 16.sp)
        Label("${weather.temp}°", 16.sp, weight = FontWeight.Medium)
        Label(WeatherApi.CITY, 13.sp, color = Palette.muted)
    }
}

@Composable
fun PrivacyChip(privacy: Privacy, modifier: Modifier = Modifier) {
    val color = if (privacy.clean) Palette.positive else Palette.warning
    Row(
        modifier.glassPanel(PillShape).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ShieldIcon(color, privacy.clean, Modifier.size(12.dp, 14.dp))
        Label(privacyText(privacy), 13.sp, color = color, weight = FontWeight.Medium)
    }
}

@Composable
fun MediaChip(player: NowPlaying, modifier: Modifier = Modifier) {
    val track = player.track ?: return
    Row(
        modifier.glassPanel(PillShape).padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GlyphIcon(if (track.playing) Glyph.Play else Glyph.Pause, Modifier.size(10.dp))
        Label(track.title, 13.sp, modifier = Modifier.width(160.dp))
    }
}

@Composable
fun WeatherWidget(weather: Weather?, size: WidgetSize, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.glassPanel().padding(horizontal = 20.dp, vertical = 16.dp)) {
        if (weather == null) {
            Column {
                Label(WeatherApi.CITY, 15.sp, weight = FontWeight.SemiBold)
                Label(Palette.lower("Loading weather…"), 13.sp, color = Palette.muted)
            }
            return@BoxWithConstraints
        }
        val large = size == WidgetSize.Large
        val showDays = large && maxWidth >= 380.dp
        val showHours = large && maxHeight >= 100.dp
        Row(Modifier.fillMaxSize()) {
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = if (showHours) Arrangement.SpaceEvenly else Arrangement.Top,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Label(weatherSymbol(weather.code, weather.day), 30.sp)
                    Spacer(Modifier.width(10.dp))
                    Label("${weather.temp}°", 38.sp, weight = FontWeight.Light)
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Label(WeatherApi.CITY, 14.sp, weight = FontWeight.SemiBold)
                        Label(Palette.lower("H ${weather.max}°  L ${weather.min}°"), 12.sp, color = Palette.muted)
                    }
                }
                if (showHours) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        weather.hours.take(if (showDays) 5 else 4).forEach { hour ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Label(hour.label, 11.sp, color = Palette.muted)
                                Label(weatherSymbol(hour.code, hour.day), 15.sp)
                                Label("${hour.temp}°", 12.sp, weight = FontWeight.Medium)
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.height(4.dp))
                    Label(Palette.lower(weatherText(weather.code)), 12.sp, color = Palette.muted)
                }
            }
            if (showDays) {
                Spacer(Modifier.width(18.dp))
                Box(Modifier.width(1.dp).fillMaxHeight().background(Palette.edge))
                Spacer(Modifier.width(16.dp))
                Column(
                    Modifier.width(118.dp).fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    weather.days.forEach { day ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Label(Palette.lower(day.label), 12.sp, color = Palette.muted, modifier = Modifier.width(34.dp))
                            Label(weatherSymbol(day.code), 14.sp)
                            Spacer(Modifier.weight(1f))
                            Label("${day.max}°", 12.sp, weight = FontWeight.Medium)
                            Spacer(Modifier.width(6.dp))
                            Label("${day.min}°", 12.sp, color = Palette.faint)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MediaWidget(player: NowPlaying, size: WidgetSize, modifier: Modifier = Modifier) {
    val track = player.track
    val large = size == WidgetSize.Large
    BoxWithConstraints(modifier.glassPanel().padding(16.dp)) {
        val artSize: Dp = if (large) min(maxHeight, maxWidth * 0.42f) else min(maxHeight, 56.dp)
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(artSize).clip(Palette.shape(14.dp)).background(if (Palette.terminal) Palette.backdrop else Palette.glass),
                contentAlignment = Alignment.Center,
            ) {
                val art = track?.art
                if (art != null) {
                    Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Label("♪", (artSize.value * 0.4f).sp, color = Palette.muted)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (track == null) {
                    Label(Palette.lower("Nothing playing"), 15.sp, weight = FontWeight.SemiBold)
                    Label(Palette.lower("Music shows up here"), 12.sp, color = Palette.muted)
                } else {
                    Label(track.title, 15.sp, weight = FontWeight.SemiBold)
                    Label(track.artist, 12.sp, color = Palette.muted)
                    if (large) Label(track.source, 11.sp, color = Palette.faint)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (large) RoundButton(Glyph.Previous) { player.previous() }
                        RoundButton(if (track.playing) Glyph.Pause else Glyph.Play) { player.toggle() }
                        if (large) RoundButton(Glyph.Next) { player.next() }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundButton(glyph: Glyph, onClick: () -> Unit) {
    GlassSurface(onClick = onClick, modifier = Modifier.size(36.dp), shape = RoundShape, focusedScale = 1.12f) {
        GlyphIcon(glyph, Modifier.size(12.dp).align(Alignment.Center))
    }
}
