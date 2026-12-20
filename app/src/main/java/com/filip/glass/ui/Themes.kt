package com.filip.glass.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class Scene { Aurora, Skyline, Pastel, RetroSun, NorthernLights, Forest, Wave, Moon, Matte }

@Immutable
data class Theme(
    val id: String,
    val name: String,
    val scene: Scene,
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
    scene: Scene,
    backdrop: Color,
    accent: Color,
    text: Color,
    tones: List<Color>,
    sheet: Color,
    tileRadius: Dp = 16.dp,
    panelRadius: Dp = 24.dp,
    solid: Color? = null,
) = Theme(
    id = id,
    name = name,
    scene = scene,
    backdrop = backdrop,
    accent = accent,
    text = text,
    muted = text.copy(alpha = 0.64f),
    faint = text.copy(alpha = 0.42f),
    glass = solid ?: text.copy(alpha = 0.09f),
    glassFocused = solid?.let { accent.copy(alpha = 0.30f).compositeOver(it) } ?: text.copy(alpha = 0.26f),
    edge = if (solid != null) text.copy(alpha = 0.10f) else text.copy(alpha = 0.16f),
    edgeFocused = accent,
    sheet = sheet,
    tileRadius = tileRadius,
    panelRadius = panelRadius,
    tones = tones,
)

private fun Color.compositeOver(background: Color): Color {
    val a = alpha + background.alpha * (1f - alpha)
    fun mix(top: Float, bottom: Float) = (top * alpha + bottom * background.alpha * (1f - alpha)) / a
    return Color(mix(red, background.red), mix(green, background.green), mix(blue, background.blue), a)
}

val Themes: List<Theme> = listOf(
    glassTheme(
        id = "glass",
        name = "Glass",
        scene = Scene.Aurora,
        backdrop = Color(0xFF070B18),
        accent = Color(0xFF64D2FF),
        text = Color.White,
        tones = listOf(Color(0xFF4A3AB8), Color(0xFF1C8FA8), Color(0xFFB03A86), Color(0xFF2A4FD0)),
        sheet = Color(0xF0141A2E),
    ),
    glassTheme(
        id = "tokyo-night",
        name = "Tokyo Night",
        scene = Scene.Skyline,
        backdrop = Color(0xFF1A1B26),
        accent = Color(0xFF7AA2F7),
        text = Color(0xFFC0CAF5),
        tones = listOf(Color(0xFFBB9AF7), Color(0xFFFF007C), Color(0xFF7DCFFF), Color(0xFFE0AF68)),
        sheet = Color(0xF216161E),
    ),
    glassTheme(
        id = "catppuccin",
        name = "Catppuccin",
        scene = Scene.Pastel,
        backdrop = Color(0xFF1E1E2E),
        accent = Color(0xFFCBA6F7),
        text = Color(0xFFCDD6F4),
        tones = listOf(Color(0xFFCBA6F7), Color(0xFFF5C2E7), Color(0xFF89B4FA), Color(0xFFFAB387)),
        sheet = Color(0xF2181825),
        tileRadius = 20.dp,
        panelRadius = 28.dp,
    ),
    glassTheme(
        id = "gruvbox",
        name = "Gruvbox",
        scene = Scene.RetroSun,
        backdrop = Color(0xFF282828),
        accent = Color(0xFFFE8019),
        text = Color(0xFFEBDBB2),
        tones = listOf(Color(0xFFFABD2F), Color(0xFFFE8019), Color(0xFFFB4934), Color(0xFF3C3836)),
        sheet = Color(0xF61D2021),
        tileRadius = 6.dp,
        panelRadius = 8.dp,
        solid = Color(0xE6282828),
    ),
    glassTheme(
        id = "nord",
        name = "Nord",
        scene = Scene.NorthernLights,
        backdrop = Color(0xFF2E3440),
        accent = Color(0xFF88C0D0),
        text = Color(0xFFECEFF4),
        tones = listOf(Color(0xFFA3BE8C), Color(0xFF88C0D0), Color(0xFFB48EAD), Color(0xFF434C5E)),
        sheet = Color(0xF2242933),
    ),
    glassTheme(
        id = "everforest",
        name = "Everforest",
        scene = Scene.Forest,
        backdrop = Color(0xFF2D353B),
        accent = Color(0xFFA7C080),
        text = Color(0xFFD3C6AA),
        tones = listOf(Color(0xFFA7C080), Color(0xFF83C092), Color(0xFFDBBC7F), Color(0xFF232A2E)),
        sheet = Color(0xF4232A2E),
        tileRadius = 12.dp,
        panelRadius = 18.dp,
    ),
    glassTheme(
        id = "kanagawa",
        name = "Kanagawa",
        scene = Scene.Wave,
        backdrop = Color(0xFF1F1F28),
        accent = Color(0xFF7E9CD8),
        text = Color(0xFFDCD7BA),
        tones = listOf(Color(0xFF223249), Color(0xFF2D4F67), Color(0xFF7E9CD8), Color(0xFFC34043)),
        sheet = Color(0xF416161D),
        tileRadius = 10.dp,
        panelRadius = 14.dp,
    ),
    glassTheme(
        id = "rose-pine",
        name = "Rosé Pine",
        scene = Scene.Moon,
        backdrop = Color(0xFF191724),
        accent = Color(0xFFEBBCBA),
        text = Color(0xFFE0DEF4),
        tones = listOf(Color(0xFFEBBCBA), Color(0xFFC4A7E7), Color(0xFF9CCFD8), Color(0xFF26233A)),
        sheet = Color(0xF41F1D2E),
        tileRadius = 18.dp,
        panelRadius = 26.dp,
    ),
    glassTheme(
        id = "matte-black",
        name = "Matte Black",
        scene = Scene.Matte,
        backdrop = Color(0xFF0D0D0D),
        accent = Color(0xFFE68E0D),
        text = Color(0xFFEAEAEA),
        tones = listOf(Color(0xFFE68E0D), Color(0xFF1A1A1A), Color(0xFF8A8A8D), Color(0xFF121212)),
        sheet = Color(0xFA121212),
        tileRadius = 8.dp,
        panelRadius = 10.dp,
        solid = Color(0xF0161616),
    ),
)

fun themeById(id: String?): Theme = Themes.firstOrNull { it.id == id } ?: Themes.first()

val LocalTheme = staticCompositionLocalOf { Themes.first() }
