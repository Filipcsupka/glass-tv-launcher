package io.github.glasstv.ui.kit

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.glasstv.Tile
import io.github.glasstv.ui.theme.FocusStyle
import io.github.glasstv.ui.theme.LocalTheme
import io.github.glasstv.ui.theme.SurfaceStyle

@Composable
fun ArtCard(
    image: ImageBitmap?,
    focus: FocusProgress,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    val theme = LocalTheme.current
    Surface(
        modifier = Modifier.focusScale(focus, theme.metrics.cardScale).then(modifier),
        kind = SurfaceKind.Card,
        focus = focus,
        selected = selected,
        clip = true,
        alignment = Alignment.Center,
    ) {
        if (image != null) Image(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        overlay()
    }
}

@Composable
fun TileArt(
    tile: Tile,
    focus: FocusProgress,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    val theme = LocalTheme.current
    val art = if (tile.isInput) null else rememberAppArt(tile)
    ArtCard(art?.image, focus, modifier, selected) {
        when {
            tile.isPlayStation -> Box(
                Modifier.fillMaxSize().drawWithCache {
                    val art = PlayStationArt.card(size.width, size.height, theme.surface == SurfaceStyle.Flat)
                    onDrawBehind { drawIntoCanvas { art.draw(it.nativeCanvas) } }
                },
            )
            art != null && art.plain -> Box(
                Modifier.fillMaxSize().drawBehind {
                    if (theme.surface == SurfaceStyle.Flat) {
                        val bar = 2.dp.toPx()
                        drawRect(Color(art.tint), Offset(bar, bar), Size(bar, size.height - bar * 2f))
                    }
                },
            )
            tile.isInput -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Glyph.Input, theme.colors.text, size = 28.dp)
                Txt(theme.text(tile.port ?: "HDMI"), theme.type.label, Modifier.padding(top = 6.dp), color = theme.colors.muted)
            }
        }
        overlay()
    }
}

@Composable
fun CardLabel(
    title: String,
    focus: FocusProgress,
    cardHeight: Dp,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    val theme = LocalTheme.current
    val colors = theme.colors
    val metrics = theme.metrics
    val lift = cardHeight * ((metrics.cardScale - 1f) / 2f) +
        if (theme.focus == FocusStyle.ScaleRing) metrics.focusGap + metrics.focusBorder else 0.dp
    Column(
        modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .graphicsLayer { translationY = lift.toPx() * focus.value },
    ) {
        Row {
            Txt(
                theme.text(title),
                theme.type.label,
                color = { lerp(colors.muted, colors.text, focus.value) },
                modifier = Modifier.weight(1f, fill = false),
            )
            if (theme.focus == FocusStyle.BorderCaret) {
                Txt("\u2588", theme.type.label, color = { colors.focusEnd.copy(alpha = focus.value) })
            }
        }
        if (detail != null) {
            Txt(theme.text(detail), theme.type.label.copy(fontWeight = FontWeight.Normal), color = colors.faint)
        }
    }
}

@Composable
fun ProgressLine(fraction: Float, modifier: Modifier = Modifier) {
    val theme = LocalTheme.current
    val colors = theme.colors
    val rounded = theme.metrics.chipRadius > 0.dp
    Box(
        modifier.height(4.dp).drawBehind {
            val radius = if (rounded) CornerRadius(size.height / 2f) else CornerRadius.Zero
            drawRoundRect(colors.outline, cornerRadius = radius)
            drawRoundRect(
                colors.accent,
                size = Size(size.width * fraction.coerceIn(0f, 1f), size.height),
                cornerRadius = radius,
            )
        },
    )
}

@Composable
fun CheckBadge(modifier: Modifier = Modifier) {
    val theme = LocalTheme.current
    val colors = theme.colors
    val rounded = theme.metrics.chipRadius > 0.dp
    Box(
        modifier.size(22.dp).drawBehind {
            val radius = if (rounded) CornerRadius(size.height / 2f) else CornerRadius.Zero
            drawRoundRect(colors.accent, cornerRadius = radius)
            val inset = size.width * 0.18f
            drawContext.transform.translate(inset, inset)
            drawGlyph(Glyph.Check, colors.onAccent, size.width - inset * 2f)
            drawContext.transform.translate(-inset, -inset)
        },
    )
}
