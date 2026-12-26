package io.github.glasstv.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import io.github.glasstv.Tile
import androidx.compose.ui.unit.dp

enum class SurfaceStyle { Glass, Flat }

enum class FocusStyle { ScaleRing, BorderCaret }

enum class BarStyle { Pills, Waybar }

enum class LabelStyle { Plain, Terminal }

enum class AmbientStyle { Clock, Fetch }

@Immutable
data class Palette(
    val background: Color,
    val deep: Color,
    val surface: Color,
    val surfaceFocused: Color,
    val outline: Color,
    val text: Color,
    val muted: Color,
    val faint: Color,
    val heading: Color,
    val accent: Color,
    val accentEnd: Color,
    val focusStart: Color,
    val focusEnd: Color,
    val onAccent: Color,
    val positive: Color,
    val warning: Color,
    val spectrum: List<Color>,
)

@Immutable
data class Type(
    val giant: TextStyle,
    val display: TextStyle,
    val headline: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val label: TextStyle,
    val kicker: TextStyle,
    val clock: TextStyle,
)

@Immutable
data class Metrics(
    val cardRadius: Dp,
    val panelRadius: Dp,
    val chipRadius: Dp,
    val border: Dp,
    val focusBorder: Dp,
    val focusGap: Dp,
    val cardScale: Float,
    val chipScale: Float,
    val cardGap: Dp,
    val barHeight: Dp,
)

@Immutable
data class Theme(
    val id: String,
    val name: String,
    val colors: Palette,
    val type: Type,
    val metrics: Metrics,
    val font: FontFamily,
    val surface: SurfaceStyle,
    val focus: FocusStyle,
    val bar: BarStyle,
    val labels: LabelStyle,
    val ambient: AmbientStyle,
) {
    val cardShape: Shape = RoundedCornerShape(metrics.cardRadius)
    val panelShape: Shape = RoundedCornerShape(metrics.panelRadius)
    val chipShape: Shape = RoundedCornerShape(metrics.chipRadius)

    fun overshoot(extent: Dp): Dp = when (focus) {
        FocusStyle.ScaleRing -> extent * ((metrics.cardScale - 1f) / 2f) + (metrics.focusGap + metrics.focusBorder) * metrics.cardScale
        FocusStyle.BorderCaret -> 0.dp
    }

    fun tileLabel(tile: Tile): String = when {
        !tile.isPlayStation -> tile.label
        labels == LabelStyle.Terminal -> "ps5"
        else -> "PlayStation 5"
    }

    fun section(plain: String, path: String): String = when (labels) {
        LabelStyle.Plain -> plain
        LabelStyle.Terminal -> "~/$path"
    }

    fun kicker(plain: String, command: String): String = when (labels) {
        LabelStyle.Plain -> plain.uppercase()
        LabelStyle.Terminal -> "$ $command"
    }

    fun text(value: String): String = when (labels) {
        LabelStyle.Plain -> value
        LabelStyle.Terminal -> value.lowercase()
    }

    fun action(plain: String): String = when (labels) {
        LabelStyle.Plain -> plain
        LabelStyle.Terminal -> "[ ${plain.lowercase()} ]"
    }
}

val Themes: List<Theme> = listOf(GlassTheme, OmarchyTheme)

fun themeById(id: String?): Theme = Themes.firstOrNull { it.id == id } ?: GlassTheme

val LocalTheme = staticCompositionLocalOf { GlassTheme }

object Safe {
    val horizontal = 48.dp
    val vertical = 27.dp
}
