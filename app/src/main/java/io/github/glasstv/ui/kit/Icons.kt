package io.github.glasstv.ui.kit

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private const val CLOUD = "M7 18.5a4.5 4.5 0 0 1-.6-8.96A6 6 0 0 1 18 11a3.75 3.75 0 0 1-.5 7.5Z"
private const val HIGH_CLOUD = "M7 15.5a4.5 4.5 0 0 1-.6-8.96A6 6 0 0 1 18 8a3.75 3.75 0 0 1-.5 7.5Z"
private const val WIFI_DOT = "M12 18.5h.01"
private const val WIFI_LOW = "M9.2 15.6a4 4 0 0 1 5.6 0"
private const val WIFI_MID = "M6.4 12.8a8 8 0 0 1 11.2 0"
private const val WIFI_HIGH = "M3.6 10a12 12 0 0 1 16.8 0"
private const val SHIELD = "M12 3l7 2.8v5.4c0 4.3-2.9 8.2-7 9.8c-4.1-1.6-7-5.5-7-9.8V5.8Z"

enum class Glyph(private val data: String, val filled: Boolean = false) {
    Sun(
        "M12 8a4 4 0 1 0 0 8a4 4 0 1 0 0-8ZM12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2" +
            "M5.3 5.3l1.4 1.4M17.3 17.3l1.4 1.4M5.3 18.7l1.4-1.4M17.3 6.7l1.4-1.4",
    ),
    Moon("M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5Z"),
    Cloud(CLOUD),
    PartlyCloudy(
        "M8 3v1.5M3.2 5.2l1.1 1.1M2 10h1.5M12.8 5.2l-1.1 1.1M5.2 12.4A4 4 0 1 1 11.6 8.2" +
            "M10 19.5a3.5 3.5 0 0 1-.4-6.97A4.8 4.8 0 0 1 18.8 13.6a3 3 0 0 1-.3 5.9Z",
    ),
    Rain("${HIGH_CLOUD}M8.5 18.5l-1 2.5M12.5 18.5l-1 2.5M16.5 18.5l-1 2.5"),
    Drizzle("${HIGH_CLOUD}M9.5 18.5l-.6 1.5M14.5 18.5l-.6 1.5"),
    Snow("${HIGH_CLOUD}M8 19h.01M12 21h.01M16 19h.01"),
    Fog("M4 9h16M6 13h14M4 17h12"),
    Storm("${HIGH_CLOUD}M12.5 16.5l-2 3h3l-2 3"),
    Shield("${SHIELD}M9 12l2.2 2.2L15.2 10"),
    ShieldAlert("${SHIELD}M12 8.5v4M12 15.5h.01"),
    Sliders(
        "M4 7h10M18 7h2M4 17h2M10 17h10M14 7a2 2 0 1 0 4 0a2 2 0 1 0-4 0Z" +
            "M6 17a2 2 0 1 0 4 0a2 2 0 1 0-4 0Z",
    ),
    Play("M8 5.5v13l11-6.5Z", filled = true),
    Pause("M7 5h3.5v14H7ZM13.5 5H17v14h-3.5Z", filled = true),
    Next("M5 5.5v13l9.5-6.5ZM16.5 5.5h2.5v13h-2.5Z", filled = true),
    Previous("M19 5.5v13L9.5 12ZM5 5.5h2.5v13H5Z", filled = true),
    Grid("M5 5h5.5v5.5H5ZM13.5 5H19v5.5h-5.5ZM5 13.5h5.5V19H5ZM13.5 13.5H19V19h-5.5Z"),
    Plus("M12 5v14M5 12h14"),
    Check("M5 12.5l4.5 4.5L19 7.5"),
    Input("M4 8h16v5l-3 4H7l-3-4ZM9 11.5h6"),
    Note("M9 18V6l10-2v12M9 18a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0ZM19 16a2.5 2.5 0 1 1-5 0a2.5 2.5 0 1 1 5 0Z"),
    Move("M8 7l-5 5l5 5M16 7l5 5l-5 5M3 12h18"),
    Remove("M5 7h14M10 7V4.5h4V7M7 7l1 12.5h8L17 7"),
    Close("M6 6l12 12M18 6L6 18"),
    Home("M4 11l8-7l8 7v8.5h-5.5V14h-5v5.5H4Z"),
    WifiLow("$WIFI_DOT$WIFI_LOW"),
    WifiMid("$WIFI_DOT$WIFI_LOW$WIFI_MID"),
    WifiHigh("$WIFI_DOT$WIFI_LOW$WIFI_MID$WIFI_HIGH"),
    WifiOff("$WIFI_DOT$WIFI_LOW$WIFI_MID${WIFI_HIGH}M4 4l16 16"),
    Storage("M4 7h16v10H4ZM4 13h16M7 15.5h.01"),
    ;

    val path: Path by lazy(LazyThreadSafetyMode.NONE) { PathParser().parsePathString(data).toPath() }
}

fun DrawScope.drawGlyph(glyph: Glyph, tint: Color, extent: Float) {
    val factor = extent / 24f
    scale(factor, factor, pivot = Offset.Zero) {
        drawPath(
            glyph.path,
            tint,
            style = if (glyph.filled) Fill else Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
fun Icon(glyph: Glyph, tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Box(modifier.size(size).drawBehind { drawGlyph(glyph, tint, this.size.minDimension) })
}

fun weatherGlyph(code: Int, day: Boolean): Glyph = when (code) {
    0 -> if (day) Glyph.Sun else Glyph.Moon
    1, 2 -> if (day) Glyph.PartlyCloudy else Glyph.Cloud
    3 -> Glyph.Cloud
    45, 48 -> Glyph.Fog
    in 51..57 -> Glyph.Drizzle
    in 61..67, in 80..82 -> Glyph.Rain
    in 71..77, 85, 86 -> Glyph.Snow
    in 95..99 -> Glyph.Storm
    else -> Glyph.Cloud
}
