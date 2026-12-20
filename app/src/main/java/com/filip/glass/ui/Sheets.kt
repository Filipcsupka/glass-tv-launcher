package com.filip.glass.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.filip.glass.Effects
import com.filip.glass.HomeModel
import com.filip.glass.Layout
import com.filip.glass.WidgetSize

@Composable
private fun FocusOnOpen(requester: FocusRequester) {
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { requester.requestFocus() }
    }
}

@Composable
fun TileMenu(model: HomeModel, key: String) {
    val tile = model.pinned.firstOrNull { it.key == key } ?: return
    val first = remember { FocusRequester() }
    GlassDialog(onDismiss = { model.menuFor = null }) {
        Column(
            Modifier.width(320.dp).glassPanel(fill = Palette.sheet).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Label(tile.label, 20.sp, weight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            MenuItem("Move", Modifier.focusRequester(first)) { model.startMove(key) }
            MenuItem("Remove from home") { model.unpin(key) }
            MenuItem("Cancel") { model.menuFor = null }
        }
        FocusOnOpen(first)
    }
}

@Composable
private fun MenuItem(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    GlassSurface(onClick = onClick, modifier = modifier.fillMaxWidth(), focusedScale = 1.03f) {
        Label(text, 15.sp, weight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp))
    }
}

@Composable
fun AppPicker(model: HomeModel, adding: Boolean) {
    val pinnedKeys = model.pinned.map { it.key }.toSet()
    val first = remember { FocusRequester() }
    GlassDialog(onDismiss = { model.sheet = null }) {
        Column(Modifier.size(880.dp, 476.dp).glassPanel(fill = Palette.sheet).padding(28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Label(if (adding) "Add to home" else "All apps", 22.sp, weight = FontWeight.SemiBold)
                Spacer(Modifier.width(14.dp))
                Label(
                    if (adding) "OK adds or removes · Back closes" else "Hold OK on a home tile to move or remove it",
                    13.sp,
                    color = Palette.muted,
                )
            }
            Spacer(Modifier.height(14.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(6),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(10.dp),
            ) {
                itemsIndexed(model.all, key = { _, tile -> tile.key }) { index, tile ->
                    val pinned = tile.key in pinnedKeys
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box {
                            GlassSurface(
                                onClick = {
                                    if (adding) {
                                        model.togglePin(tile.key)
                                    } else {
                                        model.sheet = null
                                        model.launch(tile)
                                    }
                                },
                                focusedScale = 1.1f,
                                selected = adding && pinned,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .then(if (index == 0) Modifier.focusRequester(first) else Modifier),
                            ) {
                                TileFace(tile, rememberArt(tile))
                            }
                            if (adding && pinned) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Palette.accent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Label("✓", 12.sp, color = Palette.backdrop, weight = FontWeight.Bold)
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Label(tile.label, 11.sp, color = Palette.muted)
                    }
                }
            }
        }
        if (model.all.isNotEmpty()) FocusOnOpen(first)
    }
}

@Composable
fun SettingsSheet(model: HomeModel) {
    val first = remember { FocusRequester() }
    GlassDialog(onDismiss = { model.sheet = null }) {
        Column(
            Modifier.width(720.dp).glassPanel(fill = Palette.sheet).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Label("Settings", 20.sp, weight = FontWeight.SemiBold)
            Themes.chunked(5).forEachIndexed { rowIndex, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    row.forEachIndexed { index, theme ->
                        ThemeCard(
                            theme = theme,
                            selected = theme.id == themeById(model.themeId).id,
                            modifier = if (rowIndex == 0 && index == 0) Modifier.focusRequester(first) else Modifier,
                        ) { model.updateTheme(theme.id) }
                    }
                }
            }
            Choices("Layout", Layout.entries, model.layout, { it.title }, null, model::updateLayout)
            Choices("Effects", Effects.entries, model.effects, { it.title }, null, model::updateEffects)
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                Choices("Weather", WidgetSize.entries, model.weatherSize, { it.title }, null, model::updateWeatherSize)
                Choices("Music", WidgetSize.entries, model.mediaSize, { it.title }, null, model::updateMediaSize)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Pill("Android settings") {
                    model.sheet = null
                    model.openSettings()
                }
                Pill("Google TV home") {
                    model.sheet = null
                    model.openStockHome()
                }
            }
            Label(
                "Weather by Open-Meteo.com (CC BY 4.0) · New releases by TMDB",
                11.sp,
                color = Palette.faint,
            )
        }
        FocusOnOpen(first)
    }
}

@Composable
private fun ThemeCard(theme: Theme, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        GlassSurface(
            onClick = onClick,
            selected = selected,
            focusedScale = 1.08f,
            shape = RoundedCornerShape(12.dp),
            modifier = modifier.size(118.dp, 62.dp),
        ) {
            Canvas(Modifier.fillMaxSize()) { drawScene(theme) }
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .size(40.dp, 10.dp)
                    .clip(PillShape)
                    .background(theme.accent),
            )
        }
        Spacer(Modifier.height(4.dp))
        Label(theme.name, 11.sp, color = if (selected) Palette.text else Palette.muted)
    }
}

@Composable
fun WeatherSheet(model: HomeModel) {
    GlassDialog(onDismiss = { model.sheet = null }) {
        Column(
            Modifier.width(640.dp).glassPanel(fill = Palette.sheet).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            WeatherWidget(model.weather, WidgetSize.Large, Modifier.fillMaxWidth().height(200.dp))
            Label("Back closes · Weather by Open-Meteo.com", 11.sp, color = Palette.faint)
        }
    }
}

@Composable
private fun <T> Choices(
    title: String,
    options: List<T>,
    current: T,
    label: (T) -> String,
    requester: FocusRequester?,
    onSelect: (T) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Label(title, 14.sp, color = Palette.muted, modifier = Modifier.width(72.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            options.forEachIndexed { index, option ->
                val modifier = if (index == 0 && requester != null) Modifier.focusRequester(requester) else Modifier
                Pill(label(option), modifier, selected = option == current) { onSelect(option) }
            }
        }
    }
}
