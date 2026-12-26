package io.github.glasstv.ui.kit

import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Shader
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.layout.findRootCoordinates
import io.github.glasstv.ui.theme.FocusStyle
import io.github.glasstv.ui.theme.LocalTheme
import io.github.glasstv.ui.theme.SurfaceStyle
import kotlin.math.roundToInt

enum class SurfaceKind { Card, Chip, Panel }

private val glassTint = Color(0x1F0A0F1E)
private val glassBase = Color(0x4D0C101C)
private val glassSheen = Color(0x1FFFFFFF)
private val glassHighlight = Color(0x2EFFFFFF)
private val glassShade = Color(0x29000000)
private val glassEdgeTop = Color(0x8CFFFFFF)
private val glassEdgeBottom = Color(0x1AFFFFFF)

@Composable
fun Surface(
    modifier: Modifier = Modifier,
    kind: SurfaceKind = SurfaceKind.Card,
    focus: FocusProgress? = null,
    selected: Boolean = false,
    filled: Boolean = true,
    frosted: Boolean = false,
    clip: Boolean = false,
    quiet: Boolean = false,
    alignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit,
) {
    val theme = LocalTheme.current
    val colors = theme.colors
    val metrics = theme.metrics
    val backdrop = LocalBackdrop.current
    val sample = frosted && theme.surface == SurfaceStyle.Glass
    var origin by remember { mutableStateOf(Offset.Zero) }
    var root by remember { mutableStateOf(IntSize.Zero) }
    val radiusDp = when (kind) {
        SurfaceKind.Card -> metrics.cardRadius
        SurfaceKind.Chip -> metrics.chipRadius
        SurfaceKind.Panel -> metrics.panelRadius
    }
    val shape = when (kind) {
        SurfaceKind.Card -> theme.cardShape
        SurfaceKind.Chip -> theme.chipShape
        SurfaceKind.Panel -> theme.panelShape
    }
    val tracked = if (sample) {
        modifier.onGloballyPositioned {
            val center = it.localToRoot(Offset(it.size.width / 2f, it.size.height / 2f))
            origin = Offset(
                (center.x - it.size.width / 2f).roundToInt().toFloat(),
                (center.y - it.size.height / 2f).roundToInt().toFloat(),
            )
            root = it.findRootCoordinates().size
        }
    } else {
        modifier
    }
    Box(
        tracked
            .drawWithCache {
                val radius = CornerRadius(radiusDp.toPx().coerceAtMost(size.minDimension / 2f))
                val border = metrics.border.toPx()
                val ring = metrics.focusBorder.toPx()
                val gap = metrics.focusGap.toPx()
                val outset = gap + ring / 2f
                val ringRadius = CornerRadius(radius.x + outset)
                val ringOffset = Offset(-outset, -outset)
                val ringSize = Size(size.width + outset * 2f, size.height + outset * 2f)
                val inset = Offset(border / 2f, border / 2f)
                val insetSize = Size(size.width - border, size.height - border)
                val insetRadius = CornerRadius((radius.x - border / 2f).coerceAtLeast(0f))
                val edge = Brush.verticalGradient(listOf(glassEdgeTop, glassEdgeBottom))
                val highlight = Brush.verticalGradient(listOf(glassHighlight, Color.Transparent), endY = size.height * 0.5f)
                val shade = Brush.verticalGradient(listOf(Color.Transparent, glassShade), startY = size.height * 0.6f)
                val active = Brush.linearGradient(
                    listOf(colors.focusStart, colors.focusEnd),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
                val frost = if (sample) backdrop.frost else null
                val frostBrush = if (frost != null && root.width > 0) {
                    val shader = BitmapShader(frost.asAndroidBitmap(), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                    shader.setLocalMatrix(
                        Matrix().apply {
                            setScale(root.width.toFloat() / frost.width, root.height.toFloat() / frost.height)
                            postTranslate(-origin.x, -origin.y)
                        },
                    )
                    ShaderBrush(shader)
                } else {
                    null
                }
                onDrawWithContent {
                    val amount = focus?.value ?: 0f
                    when (theme.surface) {
                        SurfaceStyle.Glass -> {
                            if (frostBrush != null) {
                                drawRoundRect(frostBrush, cornerRadius = radius)
                                drawRoundRect(glassTint, cornerRadius = radius)
                            }
                            if (filled || frosted) {
                                if (frostBrush == null && kind == SurfaceKind.Card) drawRoundRect(glassBase, cornerRadius = radius)
                                drawRoundRect(lerp(colors.surface, colors.surfaceFocused, amount), cornerRadius = radius)
                                drawRoundRect(highlight, cornerRadius = radius)
                                drawRoundRect(shade, cornerRadius = radius)
                                if (sample) drawRoundRect(glassSheen, alpha = amount, cornerRadius = radius)
                                drawRoundRect(edge, inset, insetSize, insetRadius, style = Stroke(border))
                            }
                        }
                        SurfaceStyle.Flat -> when {
                            kind == SurfaceKind.Panel -> drawRect(colors.background)
                            quiet -> if (amount > 0f) drawRect(colors.surfaceFocused, alpha = amount)
                            filled || frosted -> drawRect(lerp(colors.surface, colors.surfaceFocused, amount))
                        }
                    }
                    drawContent()
                    when (theme.focus) {
                        FocusStyle.ScaleRing -> {
                            if (selected) {
                                drawRoundRect(colors.accent, ringOffset, ringSize, ringRadius, style = Stroke(ring))
                            } else if (amount > 0f) {
                                drawRoundRect(
                                    colors.focusStart,
                                    ringOffset,
                                    ringSize,
                                    ringRadius,
                                    style = Stroke(ring),
                                    alpha = amount,
                                )
                            }
                        }
                        FocusStyle.BorderCaret -> {
                            when {
                                kind == SurfaceKind.Panel -> drawRect(active, inset, insetSize, style = Stroke(border))
                                selected -> drawRect(colors.warning, inset, insetSize, style = Stroke(border))
                                else -> {
                                    if (amount < 1f && !quiet) drawRect(colors.outline, inset, insetSize, style = Stroke(border))
                                    if (amount > 0f) drawRect(active, inset, insetSize, alpha = amount, style = Stroke(border))
                                }
                            }
                        }
                    }
                }
            }
            .then(if (clip) Modifier.clip(shape) else Modifier),
        contentAlignment = alignment,
        content = content,
    )
}
