package com.filip.glass.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import kotlinx.coroutines.delay

val Palette: Theme
    @Composable get() = LocalTheme.current

val PanelShape: Shape
    @Composable get() = RoundedCornerShape(LocalTheme.current.panelRadius)

val TileShape: Shape
    @Composable get() = RoundedCornerShape(LocalTheme.current.tileRadius)

val PillShape: Shape
    @Composable get() = LocalTheme.current.pill

val RoundShape: Shape
    @Composable get() = LocalTheme.current.round

@Composable
fun Modifier.glassPanel(shape: Shape = PanelShape, fill: Color = Palette.glass): Modifier {
    val edge = Palette.edgeBrush
    return clip(shape).background(fill).border(1.dp, edge, shape)
}

@Composable
fun Modifier.sheetPanel(): Modifier {
    val theme = Palette
    if (!theme.terminal) return glassPanel(fill = theme.sheet)
    return background(theme.sheet).border(2.dp, theme.accent)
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
    content: @Composable BoxScope.() -> Unit,
) {
    val idle = if (selected) Palette.glassSelected else Palette.glass
    val interactions = remember { MutableInteractionSource() }
    val focused = interactions.collectIsFocusedAsState()
    val scale = if (Palette.terminal) 1f else focusedScale
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier,
        interactionSource = interactions,
        shape = ClickableSurfaceDefaults.shape(shape = shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = idle,
            contentColor = Palette.text,
            focusedContainerColor = Palette.glassFocused,
            focusedContentColor = Palette.text,
            pressedContainerColor = Palette.glassFocused,
            pressedContentColor = Palette.text,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = scale),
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
        CompositionLocalProvider(LocalSurfaceFocus provides focused) {
            content()
        }
    }
}

val LocalSurfaceFocus = staticCompositionLocalOf<State<Boolean>> { mutableStateOf(false) }

@Composable
fun FocusLabel(
    text: String,
    size: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = Palette.text,
    weight: FontWeight = FontWeight.Normal,
    lower: Boolean = true,
) {
    val theme = Palette
    if (!theme.terminal) {
        Label(text, size, modifier, color, weight)
        return
    }
    val focused = LocalSurfaceFocus.current.value
    val styled = buildAnnotatedString {
        withStyle(SpanStyle(color = theme.accent, fontWeight = FontWeight.Bold)) { append(if (focused) "> " else "  ") }
        append(if (lower) text.lowercase() else text)
        withStyle(SpanStyle(color = Color.Transparent)) { append(CURSOR) }
    }
    val layout = remember { mutableStateOf<TextLayoutResult?>(null) }
    val on = remember { mutableStateOf(true) }
    if (focused) {
        LaunchedEffect(Unit) {
            on.value = true
            while (true) {
                delay(CURSOR_BLINK_MS)
                on.value = !on.value
            }
        }
    }
    val cursorColor = theme.text
    Text(
        text = styled,
        modifier = modifier.drawWithContent {
            drawContent()
            val result = layout.value ?: return@drawWithContent
            if (!focused || !on.value || result.isLineEllipsized(0)) return@drawWithContent
            val box = result.getBoundingBox(styled.length - 1)
            drawRect(cursorColor, box.topLeft, box.size)
        },
        color = if (focused) theme.text else theme.muted,
        fontSize = size,
        fontWeight = weight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { layout.value = it },
    )
}

private const val CURSOR = "\u2588"

private const val CURSOR_BLINK_MS = 500L

@Composable
fun Pill(text: String, modifier: Modifier = Modifier, selected: Boolean = false, onClick: () -> Unit) {
    GlassSurface(
        onClick = onClick,
        modifier = modifier,
        shape = PillShape,
        selected = selected,
    ) {
        FocusLabel(
            text = text,
            size = 14.sp,
            weight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = if (Palette.terminal) 8.dp else 18.dp, vertical = 8.dp),
        )
    }
}

private const val WALLPAPER_SCALE = 4f

@Composable
fun Wallpaper(theme: Theme) {
    Canvas(
        Modifier
            .fillMaxSize(1f / WALLPAPER_SCALE)
            .graphicsLayer {
                scaleX = WALLPAPER_SCALE
                scaleY = WALLPAPER_SCALE
                transformOrigin = TransformOrigin(0f, 0f)
                compositingStrategy = CompositingStrategy.Offscreen
            },
    ) {
        drawRect(theme.backdrop)
        drawRect(glow(theme.tones[0], 0.24f, Offset(size.width * 0.12f, 0f), size.width * 0.75f))
        drawRect(glow(theme.tones[1], 0.14f, Offset(size.width, size.height), size.width * 0.6f))
    }
}

private fun glow(color: Color, alpha: Float, center: Offset, radius: Float): Brush = Brush.radialGradient(
    0f to color.copy(alpha = alpha),
    0.5f to color.copy(alpha = alpha * 0.4f),
    1f to color.copy(alpha = 0f),
    center = center,
    radius = radius,
)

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

@Composable
fun ShieldIcon(color: Color, checked: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val shield = Path().apply {
            moveTo(w * 0.5f, 0f)
            lineTo(w * 0.95f, h * 0.16f)
            cubicTo(w * 0.95f, h * 0.58f, w * 0.78f, h * 0.84f, w * 0.5f, h)
            cubicTo(w * 0.22f, h * 0.84f, w * 0.05f, h * 0.58f, w * 0.05f, h * 0.16f)
            close()
        }
        val stroke = w * 0.11f
        drawPath(shield, color.copy(alpha = 0.22f))
        drawPath(shield, color, style = Stroke(width = stroke, join = StrokeJoin.Round))
        if (checked) {
            val tick = Path().apply {
                moveTo(w * 0.30f, h * 0.50f)
                lineTo(w * 0.45f, h * 0.65f)
                lineTo(w * 0.72f, h * 0.36f)
            }
            drawPath(tick, color, style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
        } else {
            drawLine(color, Offset(w * 0.5f, h * 0.30f), Offset(w * 0.5f, h * 0.56f), stroke, StrokeCap.Round)
            drawCircle(color, stroke * 0.62f, Offset(w * 0.5f, h * 0.72f))
        }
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
