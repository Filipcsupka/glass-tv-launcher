package io.github.glasstv.ui.kit

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.runtime.Composable
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import io.github.glasstv.ui.theme.BarStyle
import io.github.glasstv.ui.theme.SurfaceStyle
import io.github.glasstv.ui.theme.Theme

@Composable
fun ThemePreview(theme: Theme, modifier: Modifier = Modifier) {
    val colors = theme.colors
    Box(modifier.drawWithCache {
        val unit = size.width / 96f
        val radius = CornerRadius(theme.metrics.cardRadius.toPx() * 0.3f)
        val aurora = if (theme.surface == SurfaceStyle.Glass) {
            Brush.radialGradient(
                listOf(Color(0xB33D2FD6), Color(0x4D0E9FB3), Color.Transparent),
                center = Offset(size.width * 0.8f, size.height * 0.2f),
                radius = size.width * 0.6f,
            )
        } else {
            null
        }
        onDrawBehind {
            drawRect(colors.background)
            if (aurora != null) drawRect(aurora)
            when (theme.bar) {
                BarStyle.Pills -> {
                    drawRoundRect(colors.text, Offset(6f * unit, 6f * unit), Size(12f * unit, 3f * unit), CornerRadius(1.5f * unit))
                    repeat(3) { index ->
                        drawRoundRect(
                            colors.surfaceFocused,
                            Offset((62f + index * 10f) * unit, 5f * unit),
                            Size(8f * unit, 5f * unit),
                            CornerRadius(2.5f * unit),
                        )
                    }
                }
                BarStyle.Waybar -> {
                    drawRect(colors.deep, Offset(6f * unit, 5f * unit), Size(84f * unit, 6f * unit))
                    drawRect(colors.outline, Offset(6f * unit, 5f * unit), Size(84f * unit, 6f * unit), style = Stroke(unit * 0.6f))
                    drawRect(colors.accent, Offset(8f * unit, 6.5f * unit), Size(4f * unit, 3f * unit))
                    drawRect(colors.text, Offset(42f * unit, 7f * unit), Size(12f * unit, 2f * unit))
                }
            }
            drawRoundRect(colors.accent, Offset(6f * unit, 19f * unit), Size(14f * unit, 2f * unit), radius)
            drawRoundRect(colors.text, Offset(6f * unit, 24f * unit), Size(34f * unit, 5f * unit), radius)
            drawRoundRect(colors.faint, Offset(6f * unit, 32f * unit), Size(26f * unit, 2f * unit), radius)
            repeat(4) { index ->
                val origin = Offset((6f + index * 22f) * unit, 40f * unit)
                val extent = Size(19f * unit, 10.5f * unit)
                drawRoundRect(if (index == 0) colors.surfaceFocused else colors.surface, origin, extent, radius)
                if (theme.surface == SurfaceStyle.Flat || index == 0) {
                    drawRoundRect(
                        if (index == 0) colors.focusStart else colors.outline,
                        origin,
                        extent,
                        radius,
                        style = Stroke(unit * 0.7f),
                    )
                }
            }
        }
    })
}
