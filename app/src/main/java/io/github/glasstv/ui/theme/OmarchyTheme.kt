package io.github.glasstv.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.glasstv.R

private val mono = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold),
)

private fun mono(size: Int, line: Int, weight: FontWeight, spacing: Float = 0f) = TextStyle(
    fontFamily = mono,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = weight,
    letterSpacing = spacing.sp,
)

val OmarchyTheme = Theme(
    id = "omarchy",
    name = "Omarchy",
    colors = Palette(
        background = Color(0xFF1A1B26),
        deep = Color(0xFF13141C),
        surface = Color(0xFF24283B),
        surfaceFocused = Color(0xFF292E42),
        outline = Color(0xFF414868),
        text = Color(0xFFC0CAF5),
        muted = Color(0xFFA9B1D6),
        faint = Color(0xFF737AA2),
        heading = Color(0xFF7AA2F7),
        accent = Color(0xFF7AA2F7),
        accentEnd = Color(0xFF9ECE6A),
        focusStart = Color(0xFF33CCFF),
        focusEnd = Color(0xFF00FF99),
        onAccent = Color(0xFF13141C),
        positive = Color(0xFF9ECE6A),
        warning = Color(0xFFE0AF68),
        spectrum = listOf(
            Color(0xFFF7768E),
            Color(0xFFE0AF68),
            Color(0xFF9ECE6A),
            Color(0xFF449DAB),
            Color(0xFF7AA2F7),
            Color(0xFFAD8EE6),
        ),
    ),
    type = Type(
        giant = mono(72, 80, FontWeight.Bold, -2f),
        display = mono(36, 42, FontWeight.Bold, -1f),
        headline = mono(22, 28, FontWeight.Bold, -0.4f),
        title = mono(15, 20, FontWeight.Bold),
        body = mono(14, 21, FontWeight.Normal),
        label = mono(14, 18, FontWeight.Medium),
        kicker = mono(14, 18, FontWeight.Bold),
        clock = mono(15, 20, FontWeight.Bold),
    ),
    metrics = Metrics(
        cardRadius = 0.dp,
        panelRadius = 0.dp,
        chipRadius = 0.dp,
        border = 2.dp,
        focusBorder = 2.dp,
        focusGap = 0.dp,
        cardScale = 1f,
        chipScale = 1f,
        cardGap = 10.dp,
        barHeight = 34.dp,
    ),
    font = mono,
    surface = SurfaceStyle.Flat,
    focus = FocusStyle.BorderCaret,
    bar = BarStyle.Waybar,
    labels = LabelStyle.Terminal,
    ambient = AmbientStyle.Fetch,
)
