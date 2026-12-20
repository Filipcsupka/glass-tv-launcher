package com.filip.glass.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.filip.glass.HomeModel
import com.filip.glass.Layout
import com.filip.glass.Privacy
import com.filip.glass.Sheet
import com.filip.glass.weatherSymbol
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val barSize = 13.5.sp

@Composable
fun Waybar(model: HomeModel) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(32.dp)
            .background(TokyoNight.bgDark.copy(alpha = 0.94f))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Layout.entries.forEachIndexed { index, layout ->
                Workspace(index + 1, layout == model.layout) { model.updateLayout(layout, keepFocus = true) }
            }
            BarSeparator()
            BarText(model.layout.title.lowercase(), TokyoNight.dark5)
        }
        BarClock(Modifier.padding(horizontal = 12.dp))
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
        ) {
            model.weather?.let { weather ->
                BarButton(onClick = { model.sheet = Sheet.Weather }) {
                    Text(weatherSymbol(weather.code, weather.day), fontSize = barSize, maxLines = 1)
                    BarText("${weather.temp}°", TokyoNight.cyan)
                }
                BarSeparator()
            }
            model.nowPlaying.track?.let { track ->
                BarButton(onClick = { model.nowPlaying.toggle() }, modifier = Modifier.weight(1f, fill = false)) {
                    GlyphIcon(if (track.playing) Glyph.Pause else Glyph.Play, Modifier.size(8.dp), TokyoNight.magenta)
                    Text(
                        track.title,
                        modifier = Modifier.widthIn(max = 160.dp),
                        color = TokyoNight.magenta,
                        fontSize = barSize,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BarSeparator()
            }
            model.privacy?.let { privacy ->
                Row(
                    Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val color = if (privacy.clean) TokyoNight.green else TokyoNight.yellow
                    ShieldIcon(color, privacy.clean, Modifier.size(11.dp, 13.dp))
                    BarText(privacyText(privacy), color)
                }
                BarSeparator()
            }
            BarButton(onClick = { model.sheet = Sheet.AllApps }) { BarText("apps", TokyoNight.fg) }
            BarButton(onClick = { model.sheet = Sheet.Settings }) { BarText("settings", TokyoNight.fg) }
        }
    }
}

fun privacyText(privacy: Privacy): String =
    if (privacy.clean) "${privacy.blocked} blocked" else "${privacy.active} active"

@Composable
private fun BarText(text: String, color: Color, weight: FontWeight = FontWeight.Normal) {
    Text(text, color = color, fontSize = barSize, fontWeight = weight, maxLines = 1)
}

@Composable
private fun BarSeparator() {
    Box(Modifier.padding(horizontal = 6.dp).size(1.dp, 12.dp).background(TokyoNight.comment.copy(alpha = 0.6f)))
}

@Composable
private fun Workspace(number: Int, active: Boolean, onClick: () -> Unit) {
    val line = TokyoNight.blue
    BarButton(
        onClick = onClick,
        modifier = Modifier.drawBehind {
            if (active) drawRect(line, Offset(0f, size.height - 2.dp.toPx()), Size(size.width, 2.dp.toPx()))
        },
    ) {
        BarText(
            "$number",
            if (active) TokyoNight.blue else TokyoNight.dark5,
            if (active) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun BarButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(shape = RectangleShape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = TokyoNight.fg,
            focusedContainerColor = TokyoNight.surface,
            focusedContentColor = TokyoNight.fg,
            pressedContainerColor = TokyoNight.surface,
            pressedContentColor = TokyoNight.fg,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(border = BorderStroke(2.dp, TokyoNight.blue), shape = RectangleShape),
        ),
    ) {
        Row(
            Modifier.height(24.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = content,
        )
    }
}

@Composable
private fun BarClock(modifier: Modifier) {
    val now by produceState(LocalDateTime.now()) {
        while (true) {
            value = LocalDateTime.now()
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }
    val locale = LocalConfiguration.current.locales[0]
    val dayFormat = remember(locale) { DateTimeFormatter.ofPattern("EEE d MMM", locale) }
    val timeFormat = remember { DateTimeFormatter.ofPattern("HH:mm") }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BarText(now.format(dayFormat).lowercase(locale), TokyoNight.dark5)
        BarText(now.format(timeFormat), TokyoNight.fg, FontWeight.Bold)
    }
}
