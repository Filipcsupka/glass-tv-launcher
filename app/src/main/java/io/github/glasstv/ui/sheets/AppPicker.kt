package io.github.glasstv.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import io.github.glasstv.HomeModel
import io.github.glasstv.ui.kit.CardLabel
import io.github.glasstv.ui.kit.CheckBadge
import io.github.glasstv.ui.kit.Glyph
import io.github.glasstv.ui.kit.Pressable
import io.github.glasstv.ui.kit.Sheet
import io.github.glasstv.ui.kit.TextChip
import io.github.glasstv.ui.kit.TileArt
import io.github.glasstv.ui.kit.Txt
import io.github.glasstv.ui.theme.LocalTheme

@Composable
fun AppPicker(model: HomeModel, adding: Boolean) {
    val pinned = remember(model.pinned) { model.pinned.mapTo(HashSet()) { it.key } }
    val first = remember { FocusRequester() }
    val theme = LocalTheme.current
    Sheet(
        title = if (adding) "Add to home" else "All apps",
        path = if (adding) "apps --pin" else "apps --all",
        modifier = Modifier.size(864.dp, 486.dp),
        hint = if (adding) "OK adds or removes · Back closes" else "OK opens · Back closes",
    ) {
        if (model.all.isEmpty()) {
            Txt(theme.text("No apps installed"), theme.type.body, color = theme.colors.muted)
            Spacer(Modifier.height(20.dp))
            TextChip("Close", { model.sheet = null }, Modifier.focusRequester(first), Glyph.Close)
        } else LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(12.dp),
        ) {
            itemsIndexed(model.all, key = { _, tile -> tile.key }, contentType = { _, _ -> "tile" }) { index, tile ->
                Pressable(
                    onClick = {
                        if (adding) {
                            model.togglePin(tile.key)
                        } else {
                            model.sheet = null
                            model.launch(tile)
                        }
                    },
                    modifier = if (index == 0) Modifier.focusRequester(first) else Modifier,
                ) { focus ->
                    Column {
                        TileArt(tile, focus, Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
                            if (adding && tile.key in pinned) {
                                CheckBadge(Modifier.align(Alignment.TopEnd).padding(8.dp))
                            }
                        }
                        CardLabel(theme.tileLabel(tile), focus, 80.dp)
                    }
                }
            }
        }
    }
    FocusOnOpen(first)
}
