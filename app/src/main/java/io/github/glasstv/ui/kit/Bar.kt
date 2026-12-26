package io.github.glasstv.ui.kit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import io.github.glasstv.ui.theme.BarStyle
import io.github.glasstv.ui.theme.LocalTheme
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val clockFormat = DateTimeFormatter.ofPattern("HH:mm")
private val shortDate = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)
private val weekday = DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)

@Composable
fun rememberNow(): State<LocalDateTime> = produceState(LocalDateTime.now()) {
    while (true) {
        delay(60_000L - System.currentTimeMillis() % 60_000L)
        value = LocalDateTime.now()
    }
}

fun clockText(now: LocalDateTime): String = now.format(clockFormat)

@Composable
fun Bar(
    row: () -> Int,
    rows: Int,
    clock: Boolean,
    modifier: Modifier = Modifier,
    weather: @Composable () -> Unit,
    modules: @Composable RowScope.() -> Unit,
) {
    val theme = LocalTheme.current
    val colors = theme.colors
    val now by rememberNow()
    when (theme.bar) {
        BarStyle.Pills -> Row(
            modifier.fillMaxWidth().height(theme.metrics.barHeight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (clock) {
                Txt(clockText(now), theme.type.clock)
                Spacer(Modifier.width(12.dp))
                Txt(now.format(shortDate), theme.type.label, color = colors.muted)
            }
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                weather()
                modules()
            }
        }
        BarStyle.Waybar -> Box(
            modifier
                .fillMaxWidth()
                .height(theme.metrics.barHeight)
                .drawBehind {
                    val border = theme.metrics.border.toPx()
                    drawRect(colors.deep)
                    drawRect(
                        colors.outline,
                        Offset(border / 2f, border / 2f),
                        Size(size.width - border, size.height - border),
                        style = Stroke(border),
                    )
                }
                .padding(horizontal = 6.dp),
        ) {
            Row(
                Modifier.align(Alignment.CenterStart),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val active = row()
                repeat(rows) { index ->
                    val current = index == active
                    Box(
                        Modifier.size(26.dp, 22.dp).drawBehind { if (current) drawRect(colors.accent) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Txt("${index + 1}", theme.type.label, color = if (current) colors.onAccent else colors.faint)
                    }
                }
            }
            Row(
                Modifier.align(Alignment.Center),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Txt("${now.format(weekday).lowercase()} ${clockText(now)}", theme.type.clock)
                weather()
            }
            Row(
                Modifier.align(Alignment.CenterEnd),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = modules,
            )
        }
    }
}
