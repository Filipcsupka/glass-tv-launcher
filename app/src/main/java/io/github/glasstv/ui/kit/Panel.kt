package io.github.glasstv.ui.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.glasstv.ui.theme.LocalTheme
import io.github.glasstv.ui.theme.SurfaceStyle

@Composable
fun Scrim(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val theme = LocalTheme.current
    val backdrop = LocalBackdrop.current
    val deep = theme.colors.deep
    val glass = theme.surface == SurfaceStyle.Glass
    Box(
        modifier.fillMaxSize().drawBehind {
            val frost = if (glass) backdrop.frost else null
            if (frost != null) {
                drawImage(frost, dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                drawRect(deep, alpha = 0.58f)
            } else {
                drawRect(deep)
            }
        },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun Sheet(
    title: String,
    path: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val theme = LocalTheme.current
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(200, easing = FastOutSlowInEasing)) }
    Surface(
        modifier = modifier.graphicsLayer {
            val amount = enter.value
            translationY = (1f - amount) * 28.dp.toPx()
            val scale = 0.97f + 0.03f * amount
            scaleX = scale
            scaleY = scale
        },
        kind = SurfaceKind.Panel,
        frosted = true,
    ) {
        Column(Modifier.padding(horizontal = 32.dp, vertical = 28.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Txt(theme.section(title, path), theme.type.headline)
                if (hint != null) {
                    Spacer(Modifier.width(16.dp))
                    Txt(theme.text(hint), theme.type.label, Modifier.padding(bottom = 4.dp), color = theme.colors.faint)
                }
            }
            Spacer(Modifier.height(20.dp))
            content()
        }
    }
}
