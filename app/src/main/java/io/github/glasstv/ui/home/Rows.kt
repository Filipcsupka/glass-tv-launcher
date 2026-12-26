package io.github.glasstv.ui.home

import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.glasstv.ADD_KEY
import io.github.glasstv.HomeModel
import io.github.glasstv.Release
import io.github.glasstv.Sheet
import io.github.glasstv.Tile
import io.github.glasstv.Watched
import io.github.glasstv.ui.kit.ArtCard
import io.github.glasstv.ui.kit.CardLabel
import io.github.glasstv.ui.kit.Glyph
import io.github.glasstv.ui.kit.Icon
import io.github.glasstv.ui.kit.Pressable
import io.github.glasstv.ui.kit.ProgressLine
import io.github.glasstv.ui.kit.TileArt
import io.github.glasstv.ui.kit.Txt
import io.github.glasstv.ui.kit.rememberLocalImage
import io.github.glasstv.ui.kit.rememberRemoteImage
import io.github.glasstv.ui.theme.LocalTheme
import io.github.glasstv.ui.theme.Safe

private val headerHeight = 30.dp
private val rowPadding = 12.dp
private val topInset = 4.dp
private val trailing = 96.dp
private val wideWidth = 196.dp
private val wideHeight = 110.dp
private val tileWidth = 180.dp
private val tileHeight = 101.dp
private const val THUMBNAIL_WIDTH = 392

private fun pivot(distance: Float) = object : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = offset - distance
}

@Composable
fun Rows(model: HomeModel, state: HomeState, sections: List<Section>, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val vertical = remember(density) { pivot(with(density) { (topInset + headerHeight + rowPadding).toPx() }) }
    CompositionLocalProvider(LocalBringIntoViewSpec provides vertical) {
        Column(
            modifier
                .focusProperties { canFocus = false }
                .verticalScroll(rememberScrollState())
                .padding(top = topInset),
        ) {
            sections.forEachIndexed { index, section ->
                key(section.id) { ShelfFor(section, index, model, state) }
            }
            Spacer(Modifier.height(trailing))
        }
    }
}

@Composable
private fun ShelfFor(section: Section, index: Int, model: HomeModel, state: HomeState) {
    when (section) {
        is Section.Continue -> Shelf("Continue watching", section, section.items.size, wideWidth, state) { list ->
            items(section.items, key = { it.key }, contentType = { "wide" }) { item ->
                WatchedCard(item, model, state, index, Modifier.fadeBehind(list, item.key))
            }
        }
        is Section.Fresh -> Shelf("New on your apps", section, section.releases.size, wideWidth, state) { list ->
            items(section.releases, key = { it.id }, contentType = { "wide" }) { release ->
                ReleaseCard(release, model, state, index, Modifier.fadeBehind(list, release.id))
            }
        }
        is Section.Apps -> Shelf("Apps", section, section.tiles.size, tileWidth, state) { list ->
            items(section.tiles, key = { it.key }, contentType = { "tile" }) { tile ->
                TileCard(tile, model, state, index, Modifier.animateItem().fadeBehind(list, tile.key))
            }
            item(key = ALL_KEY, contentType = "action") {
                ActionCard(ALL_KEY, "All apps", Glyph.Grid, state, index, Modifier.animateItem().fadeBehind(list, ALL_KEY)) {
                    model.sheet = Sheet.AllApps
                }
            }
            item(key = ADD_KEY, contentType = "action") {
                ActionCard(ADD_KEY, "Add", Glyph.Plus, state, index, Modifier.animateItem().fadeBehind(list, ADD_KEY)) {
                    model.sheet = Sheet.Add
                }
            }
        }
        is Section.Inputs -> Shelf("Inputs", section, section.tiles.size, tileWidth, state) { list ->
            items(section.tiles, key = { it.key }, contentType = { "tile" }) { tile ->
                TileCard(tile, model, state, index, Modifier.fadeBehind(list, tile.key))
            }
        }
    }
}

@Composable
private fun Shelf(
    title: String,
    section: Section,
    count: Int,
    cardWidth: Dp,
    state: HomeState,
    content: LazyListScope.(LazyListState) -> Unit,
) {
    val theme = LocalTheme.current
    val density = LocalDensity.current
    val list = state.list(section.id)
    val inset = Safe.horizontal + theme.overshoot(cardWidth)
    val horizontal = remember(density, inset) { pivot(with(density) { inset.toPx() }) }
    Column {
        Row(
            Modifier.padding(start = inset, end = Safe.horizontal).height(headerHeight),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Txt(theme.section(title, section.id), theme.type.title, color = theme.colors.heading)
            Spacer(Modifier.width(10.dp))
            Txt("$count", theme.type.label, color = theme.colors.faint)
        }
        CompositionLocalProvider(LocalBringIntoViewSpec provides horizontal) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .focusProperties {
                        onEnter = {
                            try {
                                state.entry(section).requestFocus()
                            } catch (_: IllegalStateException) {
                            }
                        }
                        onExit = {
                            val direction = requestedFocusDirection
                            if (direction == FocusDirection.Left || direction == FocusDirection.Right) cancelFocusChange()
                        }
                    }
                    .focusGroup(),
                state = list,
                contentPadding = PaddingValues(horizontal = inset, vertical = rowPadding),
                horizontalArrangement = Arrangement.spacedBy(theme.metrics.cardGap),
            ) {
                content(list)
            }
        }
    }
}

private fun Modifier.fadeBehind(list: LazyListState, key: Any): Modifier = graphicsLayer {
    val items = list.layoutInfo.visibleItemsInfo
    var offset = 0
    for (index in items.indices) {
        val item = items[index]
        if (item.key == key) {
            offset = item.offset
            break
        }
    }
    alpha = if (offset >= 0) 1f else (1f + offset / (size.width * 0.2f)).coerceIn(0f, 1f)
    compositingStrategy = CompositingStrategy.ModulateAlpha
}

@Composable
private fun WideCard(
    key: String,
    image: ImageBitmap?,
    title: String,
    detail: String,
    state: HomeState,
    index: Int,
    modifier: Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    Pressable(
        onClick = onClick,
        onLongClick = onLongClick,
        onFocus = { state.focused(key, index) },
        modifier = modifier.width(wideWidth).focusRequester(state.requester(key)),
    ) { focus ->
        Column {
            ArtCard(image, focus, Modifier.size(wideWidth, wideHeight), overlay = overlay)
            CardLabel(title, focus, wideHeight, detail = detail)
        }
    }
}

@Composable
private fun WatchedCard(item: Watched, model: HomeModel, state: HomeState, index: Int, modifier: Modifier) {
    WideCard(
        key = "watch:${item.key}",
        image = if (item.localArt) {
            rememberLocalImage(item.art, item.updated / 60_000L, THUMBNAIL_WIDTH)
        } else {
            rememberRemoteImage(item.art, THUMBNAIL_WIDTH)
        },
        title = item.title,
        detail = item.subtitle.ifBlank { item.app },
        state = state,
        index = index,
        modifier = modifier,
        onClick = { model.openWatched(item) },
        onLongClick = { model.forgetWatched(item.key) },
    ) {
        if (item.duration > 0) {
            ProgressLine(item.progress, Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(8.dp))
        }
    }
}

@Composable
private fun ReleaseCard(release: Release, model: HomeModel, state: HomeState, index: Int, modifier: Modifier) {
    WideCard(
        key = "release:${release.id}",
        image = rememberRemoteImage(release.backdropSmall, THUMBNAIL_WIDTH),
        title = release.title,
        detail = "${release.provider} · ${release.kind}",
        state = state,
        index = index,
        modifier = modifier,
        onClick = { model.openRelease(release) },
    )
}

@Composable
private fun TileCard(tile: Tile, model: HomeModel, state: HomeState, index: Int, modifier: Modifier = Modifier) {
    val moving = model.moving == tile.key
    val pinned = index < state.sections.size && state.sections[index] is Section.Apps
    Pressable(
        onClick = { model.launch(tile) },
        onLongClick = if (pinned) ({ model.menuFor = tile.key }) else null,
        onFocus = { state.focused(tile.key, index) },
        modifier = modifier
            .width(tileWidth)
            .focusRequester(state.requester(tile.key))
            .onPreviewKeyEvent { event ->
                if (!moving) return@onPreviewKeyEvent false
                val down = event.type == KeyEventType.KeyDown
                when (event.key) {
                    Key.DirectionLeft -> {
                        if (down) model.move(tile.key, -1)
                        true
                    }
                    Key.DirectionRight -> {
                        if (down) model.move(tile.key, 1)
                        true
                    }
                    Key.DirectionUp, Key.DirectionDown -> true
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        if (event.type == KeyEventType.KeyUp) model.finishMove()
                        true
                    }
                    else -> false
                }
            },
    ) { focus ->
        Column {
            TileArt(tile, focus, Modifier.size(tileWidth, tileHeight), selected = moving)
            CardLabel(LocalTheme.current.tileLabel(tile), focus, tileHeight)
        }
    }
}

@Composable
private fun ActionCard(
    key: String,
    label: String,
    glyph: Glyph,
    state: HomeState,
    index: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val theme = LocalTheme.current
    Pressable(
        onClick = onClick,
        onFocus = { state.focused(key, index) },
        modifier = modifier.width(tileWidth).focusRequester(state.requester(key)),
    ) { focus ->
        Column {
            ArtCard(null, focus, Modifier.size(tileWidth, tileHeight)) {
                Icon(glyph, theme.colors.text, size = 28.dp)
            }
            CardLabel(label, focus, tileHeight)
        }
    }
}

