package io.github.glasstv.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import io.github.glasstv.HomeModel
import io.github.glasstv.ui.kit.Glyph
import io.github.glasstv.ui.kit.Sheet
import io.github.glasstv.ui.kit.TextChip

@Composable
fun TileMenu(model: HomeModel, key: String) {
    val tile = model.pinned.firstOrNull { it.key == key }
    if (tile == null) {
        LaunchedEffect(key) { if (model.menuFor == key) model.menuFor = null }
        return
    }
    val first = remember { FocusRequester() }
    Sheet(tile.label, "apps/${tile.label.lowercase().replace(' ', '-')}", Modifier.width(360.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TextChip("Move", { model.startMove(key) }, Modifier.fillMaxWidth().focusRequester(first), glyph = Glyph.Move, wide = true)
            TextChip("Remove from home", { model.unpin(key) }, Modifier.fillMaxWidth(), glyph = Glyph.Remove, wide = true)
            TextChip("Cancel", { model.menuFor = null }, Modifier.fillMaxWidth(), glyph = Glyph.Close, wide = true)
        }
    }
    FocusOnOpen(first)
}
