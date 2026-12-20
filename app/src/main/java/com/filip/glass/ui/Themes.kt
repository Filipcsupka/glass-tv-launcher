package com.filip.glass.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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
) {
    val glassSelected: Color = accent.copy(alpha = 0.32f)
    val edgeBrush: Brush = Brush.verticalGradient(
        listOf(edge.copy(alpha = (edge.alpha * 1.8f).coerceAtMost(1f)), edge.copy(alpha = edge.alpha * 0.4f)),
    )
}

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
)

val Themes: List<Theme> = listOf(
    glassTheme(
        id = "glass",
        name = "Glass",
        backdrop = Color(0xFF070B18),
        accent = Color(0xFF64D2FF),
        text = Color.White,
        tones = listOf(Color(0xFF4A3AB8), Color(0xFF1C8FA8), Color(0xFFB03A86), Color(0xFF2A4FD0)),
        sheet = Color(0xF0141A2E),
    ),
)

fun themeById(id: String?): Theme = Themes.firstOrNull { it.id == id } ?: Themes.first()

val LocalTheme = staticCompositionLocalOf { Themes.first() }
