package io.github.glasstv.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val sans = FontFamily.SansSerif

private fun sans(size: Int, line: Int, weight: FontWeight, spacing: Float = 0f) = TextStyle(
    fontFamily = sans,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = weight,
    letterSpacing = spacing.sp,
)

val GlassTheme = Theme(
    id = "glass",
    name = "Glass",
    colors = Palette(
        background = Color(0xFF05070D),
        deep = Color(0xFF02030A),
        surface = Color(0x1AFFFFFF),
        surfaceFocused = Color(0x33FFFFFF),
        outline = Color(0x38FFFFFF),
        text = Color(0xFFFFFFFF),
        muted = Color(0xB8FFFFFF),
        faint = Color(0x80FFFFFF),
        heading = Color(0xFFFFFFFF),
        accent = Color(0xFF7FD4FF),
        accentEnd = Color(0xFFB79CFF),
        focusStart = Color(0xFFFFFFFF),
        focusEnd = Color(0xFFFFFFFF),
        onAccent = Color(0xFF04121C),
        positive = Color(0xFF7BE3A6),
        warning = Color(0xFFFFC56B),
        spectrum = listOf(
            Color(0xFF7FD4FF),
            Color(0xFFB79CFF),
            Color(0xFFFF8FB1),
            Color(0xFFFFC56B),
            Color(0xFF7BE3A6),
            Color(0xFFFFFFFF),
        ),
    ),
    type = Type(
        giant = sans(96, 100, FontWeight.Light, -2f),
        display = sans(44, 48, FontWeight.Bold, -0.6f),
        headline = sans(26, 32, FontWeight.SemiBold, -0.2f),
        title = sans(17, 22, FontWeight.SemiBold),
        body = sans(15, 22, FontWeight.Normal, 0.1f),
        label = sans(14, 18, FontWeight.Medium, 0.1f),
        kicker = sans(14, 18, FontWeight.Bold, 1.4f),
        clock = sans(20, 24, FontWeight.SemiBold),
    ),
    metrics = Metrics(
        cardRadius = 12.dp,
        panelRadius = 20.dp,
        chipRadius = 12.dp,
        border = 1.dp,
        focusBorder = 2.5.dp,
        focusGap = 3.dp,
        cardScale = 1.07f,
        chipScale = 1.05f,
        cardGap = 16.dp,
        barHeight = 40.dp,
    ),
    font = sans,
    surface = SurfaceStyle.Glass,
    focus = FocusStyle.ScaleRing,
    bar = BarStyle.Pills,
    labels = LabelStyle.Plain,
    ambient = AmbientStyle.Clock,
)
