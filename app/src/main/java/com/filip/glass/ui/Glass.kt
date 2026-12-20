package com.filip.glass.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import com.filip.glass.Weather
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text

val Palette: Theme
    @Composable get() = LocalTheme.current

val PanelShape: Shape
    @Composable get() = RoundedCornerShape(LocalTheme.current.panelRadius)

val TileShape: Shape
    @Composable get() = RoundedCornerShape(LocalTheme.current.tileRadius)

val PillShape = RoundedCornerShape(50)

val PILL_RADIUS = 100.dp

@Composable
fun Modifier.glassPanel(
    shape: Shape = PanelShape,
    fill: Color = Palette.glass,
    radius: Dp = Palette.panelRadius,
): Modifier {
    val edge = Palette.edgeBrush
    return clip(shape).liquidBackdrop(radius).background(fill).border(1.dp, edge, shape)
}

@Composable
fun Label(
    text: String,
    size: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = Palette.text,
    weight: FontWeight = FontWeight.Normal,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = size,
        fontWeight = weight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun GlassSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    shape: Shape = TileShape,
    focusedScale: Float = 1.06f,
    selected: Boolean = false,
    liquid: Boolean = false,
    radius: Dp = Palette.tileRadius,
    content: @Composable BoxScope.() -> Unit,
) {
    val idle = if (selected) Palette.glassSelected else Palette.glass
    val interactions = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier,
        interactionSource = interactions,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (liquid) Color.Transparent else idle,
            contentColor = Palette.text,
            focusedContainerColor = if (liquid) Color.Transparent else Palette.glassFocused,
            focusedContentColor = Palette.text,
            pressedContainerColor = if (liquid) Color.Transparent else Palette.glassFocused,
            pressedContentColor = Palette.text,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = focusedScale),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(1.dp, if (selected) Palette.accent else Palette.edge),
                shape = shape,
            ),
            focusedBorder = Border(
                border = BorderStroke(2.dp, if (selected) Palette.accent else Palette.edgeFocused),
                shape = shape,
            ),
        ),
    ) {
        if (liquid) {
            val focused = interactions.collectIsFocusedAsState()
            val focusedFill = Palette.glassFocused
            Box(
                Modifier
                    .matchParentSize()
                    .liquidBackdrop(radius)
                    .drawBehind { drawRect(if (focused.value) focusedFill else idle) },
            )
        }
        content()
    }
}

@Composable
fun Pill(text: String, modifier: Modifier = Modifier, selected: Boolean = false, onClick: () -> Unit) {
    GlassSurface(
        onClick = onClick,
        modifier = modifier,
        shape = PillShape,
        selected = selected,
        liquid = true,
        radius = PILL_RADIUS,
    ) {
        Label(
            text = text,
            size = 14.sp,
            weight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
        )
    }
}

@Composable
fun Wallpaper(theme: Theme, weather: Weather?, accent: Color?, animate: Boolean) {
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().background(theme.backdrop))
        Atmosphere(theme, weather, accent, animate)
    }
}

@Composable
fun GlassDialog(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        DisposableEffect(window) {
            window?.setDimAmount(0.55f)
            window?.setWindowAnimations(0)
            onDispose { }
        }
        Box(contentAlignment = Alignment.Center) { content() }
    }
}

enum class Glyph { Play, Pause, Next, Previous }

@Composable
fun GlyphIcon(glyph: Glyph, modifier: Modifier = Modifier, color: Color = Palette.text) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        fun triangle(left: Float, right: Float, pointRight: Boolean) = Path().apply {
            if (pointRight) {
                moveTo(left, 0f)
                lineTo(right, h / 2f)
                lineTo(left, h)
            } else {
                moveTo(right, 0f)
                lineTo(left, h / 2f)
                lineTo(right, h)
            }
            close()
        }
        when (glyph) {
            Glyph.Play -> drawPath(triangle(w * 0.15f, w, true), color)
            Glyph.Pause -> {
                drawRect(color, Offset(w * 0.12f, 0f), Size(w * 0.28f, h))
                drawRect(color, Offset(w * 0.60f, 0f), Size(w * 0.28f, h))
            }
            Glyph.Next -> {
                drawPath(triangle(0f, w * 0.76f, true), color)
                drawRect(color, Offset(w * 0.80f, 0f), Size(w * 0.18f, h))
            }
            Glyph.Previous -> {
                drawRect(color, Offset(w * 0.02f, 0f), Size(w * 0.18f, h))
                drawPath(triangle(w * 0.24f, w, false), color)
            }
        }
    }
}
