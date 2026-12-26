package io.github.glasstv.ui.kit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.glasstv.ui.theme.BarStyle
import io.github.glasstv.ui.theme.LocalTheme

@Composable
private fun ChipBody(
    focus: FocusProgress?,
    selected: Boolean,
    frosted: Boolean,
    quiet: Boolean,
    height: Dp,
    padding: Dp,
    wide: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val theme = LocalTheme.current
    val scaled = if (focus != null) Modifier.focusScale(focus, theme.metrics.chipScale) else Modifier
    Surface(
        modifier = if (wide) scaled.fillMaxWidth() else scaled,
        kind = SurfaceKind.Chip,
        focus = focus,
        selected = selected,
        frosted = frosted,
        quiet = quiet,
    ) {
        Row(
            Modifier.height(height).padding(horizontal = padding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
    }
}

@Composable
fun Chip(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    wide: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    Pressable(onClick = onClick, modifier = modifier) { focus ->
        ChipBody(focus, selected, frosted = false, quiet = false, height = 40.dp, padding = 18.dp, wide = wide, content = content)
    }
}

@Composable
fun TextChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glyph: Glyph? = null,
    selected: Boolean = false,
    wide: Boolean = false,
) {
    val theme = LocalTheme.current
    Chip(onClick, modifier, selected, wide) {
        if (glyph != null) Icon(glyph, theme.colors.text, size = 18.dp)
        Txt(theme.action(text), theme.type.label)
    }
}

@Composable
fun BarChip(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFocus: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val theme = LocalTheme.current
    val waybar = theme.bar == BarStyle.Waybar
    Pressable(onClick = onClick, modifier = modifier, onFocus = onFocus) { focus ->
        ChipBody(
            focus,
            selected = false,
            frosted = true,
            quiet = waybar,
            height = if (waybar) theme.metrics.barHeight - 8.dp else theme.metrics.barHeight,
            padding = if (waybar) 10.dp else 14.dp,
            content = content,
        )
    }
}

@Composable
fun BarBadge(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val theme = LocalTheme.current
    val waybar = theme.bar == BarStyle.Waybar
    Box(modifier) {
        ChipBody(
            focus = null,
            selected = false,
            frosted = true,
            quiet = waybar,
            height = if (waybar) theme.metrics.barHeight - 8.dp else theme.metrics.barHeight,
            padding = if (waybar) 10.dp else 14.dp,
            content = content,
        )
    }
}
