package com.filip.glass.ui

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.filip.glass.R

@Immutable
data class Theme(
    val id: String,
    val name: String,
    val backdrop: Color,
    val accent: Color,
    val text: Color,
    val muted: Color,
    val faint: Color,
    val glass: Color,
    val glassFocused: Color,
    val edge: Color,
    val edgeFocused: Color,
    val sheet: Color,
    val tileRadius: Dp,
    val panelRadius: Dp,
    val tones: List<Color>,
    val positive: Color,
    val warning: Color,
    val terminal: Boolean = false,
    val font: FontFamily? = null,
    val gap: Dp = 16.dp,
    val textScale: Float = 1f,
) {
    val glassSelected: Color = accent.copy(alpha = 0.32f)
    val edgeBrush: Brush = if (terminal) {
        SolidColor(edge)
    } else {
        Brush.verticalGradient(
            listOf(edge.copy(alpha = (edge.alpha * 1.8f).coerceAtMost(1f)), edge.copy(alpha = edge.alpha * 0.4f)),
        )
    }
    val pill: Shape = if (terminal) RectangleShape else RoundedCornerShape(50)
    val round: Shape = if (terminal) RectangleShape else CircleShape

    fun shape(radius: Dp): Shape = if (terminal) RectangleShape else RoundedCornerShape(radius)

    fun lower(text: String): String = if (terminal) text.lowercase() else text

    fun space(glass: Dp): Dp = if (terminal) gap else glass
}

object TokyoNight {
    val bg = Color(0xFF1A1B26)
    val bgDark = Color(0xFF16161E)
    val surface = Color(0xFF24283B)
    val fg = Color(0xFFC0CAF5)
    val comment = Color(0xFF565F89)
    val dark5 = Color(0xFF737AA2)
    val blue = Color(0xFF7AA2F7)
    val cyan = Color(0xFF7DCFFF)
    val magenta = Color(0xFFBB9AF7)
    val green = Color(0xFF9ECE6A)
    val yellow = Color(0xFFE0AF68)
}

private val jetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold),
)

private fun glassTheme(
    id: String,
    name: String,
    backdrop: Color,
    accent: Color,
    text: Color,
    tones: List<Color>,
    sheet: Color,
) = Theme(
    id = id,
    name = name,
    backdrop = backdrop,
    accent = accent,
    text = text,
    muted = text.copy(alpha = 0.64f),
    faint = text.copy(alpha = 0.42f),
    glass = text.copy(alpha = 0.09f),
    glassFocused = text.copy(alpha = 0.26f),
    edge = text.copy(alpha = 0.16f),
    edgeFocused = accent,
    sheet = sheet,
    tileRadius = 16.dp,
    panelRadius = 24.dp,
    tones = tones,
    positive = Color(0xFF8BE3B4),
    warning = Color(0xFFFFC266),
)

private val omarchy = Theme(
    id = "omarchy",
    name = "Omarchy",
    backdrop = TokyoNight.bg,
    accent = TokyoNight.blue,
    text = TokyoNight.fg,
    muted = TokyoNight.fg.copy(alpha = 0.7f),
    faint = TokyoNight.dark5,
    glass = TokyoNight.surface.copy(alpha = 0.94f),
    glassFocused = Color(0xF52E3450),
    edge = TokyoNight.comment.copy(alpha = 0.7f),
    edgeFocused = TokyoNight.blue,
    sheet = TokyoNight.bgDark.copy(alpha = 0.97f),
    tileRadius = 0.dp,
    panelRadius = 0.dp,
    tones = listOf(Color(0xFF3D59A1), Color(0xFF6A4F9E)),
    positive = TokyoNight.green,
    warning = TokyoNight.yellow,
    terminal = true,
    font = jetBrainsMono,
    gap = 12.dp,
    textScale = 0.9f,
)

val Themes: List<Theme> = listOf(
    glassTheme(
        id = "glass",
        name = "Glass",
        backdrop = Color(0xFF070B18),
        accent = Color(0xFF64D2FF),
        text = Color.White,
        tones = listOf(Color(0xFF4A3AB8), Color(0xFF1C8FA8)),
        sheet = Color(0xF0141A2E),
    ),
    omarchy,
)

fun themeById(id: String?): Theme = Themes.firstOrNull { it.id == id } ?: Themes.first()

val LocalTheme = staticCompositionLocalOf { Themes.first() }
