package com.filip.glass.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.filip.glass.ADD_KEY
import com.filip.glass.HomeModel
import com.filip.glass.Release
import com.filip.glass.Sheet
import com.filip.glass.Tile
import com.filip.glass.WatchHistory
import com.filip.glass.Watched
import com.filip.glass.WeatherApi
import com.filip.glass.weatherSymbol
import com.filip.glass.weatherText
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private sealed interface Hero {
    data object Greeting : Hero
    data class Continue(val item: Watched) : Hero
    data class Feature(val release: Release) : Hero
    data class App(val tile: Tile) : Hero
}

private val heroTime = DateTimeFormatter.ofPattern("HH:mm")

private val Hero.key: String
    get() = when (this) {
        Hero.Greeting -> ""
        is Hero.Continue -> "watch:${item.key}"
        is Hero.Feature -> "release:${release.id}"
        is Hero.App -> tile.key
    }

private fun currentHero(model: HomeModel): Hero {
    val watching = WatchHistory.items
    return model.heroKey?.let { key ->
        watching.firstOrNull { "watch:${it.key}" == key }?.let { Hero.Continue(it) }
            ?: model.releases.firstOrNull { "release:${it.id}" == key }?.let { Hero.Feature(it) }
            ?: model.pinned.firstOrNull { it.key == key }?.let { Hero.App(it) }
    } ?: watching.firstOrNull()?.let { Hero.Continue(it) }
        ?: model.releases.firstOrNull()?.let { Hero.Feature(it) }
        ?: Hero.Greeting
}

private val playStationBlue = Color(0xFF0070D1)

@Composable
fun SpotlightBackdrop(model: HomeModel) {
    val hero = currentHero(model)
    val image = when (hero) {
        is Hero.Feature -> rememberRemoteImage(hero.release.backdropLarge, 1280)
        is Hero.Continue -> rememberLocalImage(hero.item.art, hero.item.updated / 60_000L)
        is Hero.App -> if (hero.tile.isPlayStation) null else rememberArt(hero.tile)?.bitmap
        Hero.Greeting -> null
    }
    val extracted = rememberContentColor(image)
    val color = if (hero is Hero.App && hero.tile.isPlayStation) playStationBlue else extracted
    LaunchedEffect(color, hero is Hero.Greeting) {
        model.heroColor = color
    }
    HeroBackdrop(hero)
}

@Composable
fun SpotlightScreen(model: HomeModel) {
    val watching = WatchHistory.items
    val hero = currentHero(model)
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 26.dp)) {
            SpotlightTopBar(model)
            Spacer(Modifier.weight(1f))
            HeroText(hero, model)
            Spacer(Modifier.height(20.dp))
            if (watching.isNotEmpty()) {
                SectionTitle("Continue watching", "${watching.size}")
                ContinueRow(model, watching) { model.heroKey = "watch:${it.key}" }
                Spacer(Modifier.height(14.dp))
            } else if (model.releases.isNotEmpty()) {
                SectionTitle("New on your apps")
                ReleaseRow(model) { model.heroKey = "release:${it.id}" }
                Spacer(Modifier.height(18.dp))
            }
            AppRow(model) { model.heroKey = it.key }
        }
    }
}

@Composable
private fun HeroBackdrop(hero: Hero) {
    val backdrop = Palette.backdrop
    Box(Modifier.fillMaxSize()) {
        updateTransition(hero, label = "hero").Crossfade(
            modifier = Modifier.align(Alignment.TopEnd).fillMaxWidth(0.74f).fillMaxHeight(0.86f),
            animationSpec = tween(380),
            contentKey = { it.key },
        ) { current ->
            Box(Modifier.fillMaxSize()) {
                when (current) {
                    is Hero.Feature -> {
                        val image = rememberRemoteImage(current.release.backdropLarge, 1280)
                        if (image != null) {
                            Image(
                                image,
                                null,
                                Modifier.align(Alignment.TopEnd).heroArea(),
                                contentScale = ContentScale.Crop,
                            )
                        }
                    }
                    is Hero.App -> {
                        val art = rememberArt(current.tile)
                        if (current.tile.isPlayStation) {
                            Box(
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .heroArea()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF00439C), playStationBlue, Color(0xFF00A3E8)),
                                        ),
                                    ),
                            )
                        } else if (art != null) {
                            Image(
                                art.bitmap,
                                null,
                                Modifier
                                    .align(Alignment.TopEnd)
                                    .heroArea()
                                    .blur(28.dp)
                                    .alpha(0.75f),
                                contentScale = ContentScale.Crop,
                            )
                        }
                    }
                    is Hero.Continue -> {
                        val image = rememberLocalImage(current.item.art, current.item.updated / 60_000L)
                        if (image != null) {
                            Image(
                                image,
                                null,
                                Modifier.align(Alignment.TopEnd).heroArea(),
                                contentScale = ContentScale.Crop,
                            )
                        }
                    }
                    Hero.Greeting -> Unit
                }
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .background(
                    Brush.horizontalGradient(
                        0f to backdrop.copy(alpha = 0.78f),
                        0.42f to backdrop.copy(alpha = 0.30f),
                        0.65f to Color.Transparent,
                    ),
                )
                .background(
                    Brush.verticalGradient(
                        0.55f to Color.Transparent,
                        1f to backdrop.copy(alpha = 0.80f),
                    ),
                ),
        )
    }
}

private fun Modifier.heroArea(): Modifier = this
    .fillMaxSize()
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(
            Brush.horizontalGradient(0f to Color.Transparent, 0.45f to Color.Black),
            blendMode = BlendMode.DstIn,
        )
        drawRect(
            Brush.verticalGradient(0f to Color.Black, 0.62f to Color.Black, 1f to Color.Transparent),
            blendMode = BlendMode.DstIn,
        )
    }

@Composable
private fun SpotlightTopBar(model: HomeModel) {
    Box(Modifier.fillMaxWidth()) {
        Row(
            Modifier.align(Alignment.CenterStart),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Pill("Glass") { model.sheet = Sheet.Settings }
            MediaPill(model)
        }
        Row(
            Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val now by produceState(LocalTime.now()) {
                while (true) {
                    value = LocalTime.now()
                    delay(60_000L - System.currentTimeMillis() % 60_000L)
                }
            }
            Label(now.format(heroTime), 26.sp, weight = FontWeight.Medium)
            model.weather?.let { weather ->
                GlassSurface(onClick = { model.sheet = Sheet.Weather }, shape = PillShape, liquid = true, radius = PILL_RADIUS) {
                    Row(
                        Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Label(weatherSymbol(weather.code, weather.day), 15.sp)
                        Label("${weather.temp}°", 15.sp, weight = FontWeight.Medium)
                    }
                }
            }
        }
        Row(
            Modifier.align(Alignment.CenterEnd).glassPanel(PillShape, radius = PILL_RADIUS).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(Palette.accent))
            Label("No ads · No tracking", 12.sp, color = Palette.muted)
        }
    }
}

@Composable
private fun MediaPill(model: HomeModel) {
    val track = model.nowPlaying.track ?: return
    GlassSurface(onClick = { model.nowPlaying.toggle() }, shape = PillShape, liquid = true, radius = PILL_RADIUS) {
        Row(
            Modifier.padding(start = 6.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.size(28.dp).clip(CircleShape).background(Palette.glass), contentAlignment = Alignment.Center) {
                val art = track.art
                if (art != null) {
                    Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Label("♪", 13.sp, color = Palette.muted)
                }
            }
            Column(Modifier.width(150.dp)) {
                Label(track.title, 12.sp, weight = FontWeight.SemiBold)
                Label(track.artist, 10.sp, color = Palette.muted)
            }
            GlyphIcon(if (track.playing) Glyph.Pause else Glyph.Play, Modifier.size(10.dp))
        }
    }
}

@Composable
private fun HeroText(hero: Hero, model: HomeModel) {
    updateTransition(hero, label = "heroText").Crossfade(animationSpec = tween(260), contentKey = { it.key }) { current ->
        Column(Modifier.fillMaxWidth(0.55f)) {
            when (current) {
                is Hero.Continue -> {
                    val item = current.item
                    Label("CONTINUE ON ${item.app.uppercase()}", 12.sp, color = Palette.accent, weight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    HeroTitle(item.title)
                    if (item.subtitle.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Label(item.subtitle, 15.sp, color = Palette.muted)
                    }
                    if (item.duration > 0) {
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ProgressBar(item.progress, Modifier.width(220.dp))
                            Spacer(Modifier.width(14.dp))
                            val minutes = (item.remaining / 60_000L).coerceAtLeast(1)
                            val doneBy = LocalTime.now().plusMinutes(minutes).format(heroTime)
                            Label("$minutes min left · done by $doneBy", 13.sp, color = Palette.muted)
                        }
                    }
                }
                is Hero.Feature -> {
                    val release = current.release
                    Label("NEW ON ${release.provider.uppercase()}", 12.sp, color = Palette.accent, weight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    HeroTitle(release.title)
                    Spacer(Modifier.height(8.dp))
                    Label(listOf(release.kind, release.year).filter { it.isNotBlank() }.joinToString(" · "), 14.sp, color = Palette.muted)
                    if (release.overview.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            release.overview,
                            color = Palette.muted,
                            fontSize = 13.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                is Hero.App -> {
                    val tile = current.tile
                    Label(if (tile.isInput) "SWITCH TO" else "OPEN", 12.sp, color = Palette.accent, weight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    HeroTitle(if (tile.isPlayStation) "PS5" else tile.label, italic = tile.isPlayStation)
                    Spacer(Modifier.height(8.dp))
                    Label(
                        when {
                            tile.isInput -> listOfNotNull(tile.label, tile.port).joinToString(" · ")
                            else -> "Press OK to open · hold OK to move or remove"
                        },
                        14.sp,
                        color = Palette.muted,
                    )
                }
                Hero.Greeting -> {
                    val hour = LocalTime.now().hour
                    Label(
                        when (hour) {
                            in 5..11 -> "GOOD MORNING"
                            in 12..17 -> "GOOD AFTERNOON"
                            else -> "GOOD EVENING"
                        },
                        12.sp,
                        color = Palette.accent,
                        weight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
                    HeroTitle(WeatherApi.CITY)
                    Spacer(Modifier.height(8.dp))
                    val weather = model.weather
                    Label(
                        if (weather != null) {
                            "${weather.temp}° · ${weatherText(weather.code)} · H ${weather.max}°  L ${weather.min}°"
                        } else {
                            "Pick something to watch"
                        },
                        14.sp,
                        color = Palette.muted,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroTitle(text: String, italic: Boolean = false) {
    Text(
        text = text.uppercase(),
        color = Palette.text,
        fontSize = if (text.length > 18) 40.sp else 54.sp,
        lineHeight = if (text.length > 18) 42.sp else 54.sp,
        fontWeight = FontWeight.Black,
        fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun SectionTitle(text: String, detail: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Label(text, 13.sp, weight = FontWeight.SemiBold, color = Palette.text)
        detail?.let {
            Spacer(Modifier.width(10.dp))
            Label(it, 12.sp, color = Palette.faint)
        }
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun ProgressBar(progress: Float, modifier: Modifier = Modifier) {
    Box(modifier.height(4.dp).clip(PillShape).background(Palette.edge)) {
        Box(Modifier.fillMaxWidth(progress).fillMaxHeight().clip(PillShape).background(Palette.accent))
    }
}

@Composable
private fun ContinueRow(model: HomeModel, items: List<Watched>, onFocus: (Watched) -> Unit) {
    val requesters = remember { HashMap<String, FocusRequester>() }
    LaunchedEffect(model.focusRequest) {
        val target = model.focusRequest.key.removePrefix("watch:")
        if (!model.focusRequest.key.startsWith("watch:")) return@LaunchedEffect
        requestFocusWhenReady { requesters[target] }
    }
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
    ) {
        items(items, key = { it.key }) { item ->
            GlassSurface(
                onClick = { model.openPackage(item.packageName) },
                onLongClick = { model.forgetWatched(item.key) },
                shape = RoundedCornerShape(18.dp),
                focusedScale = 1.05f,
                liquid = true,
                radius = 18.dp,
                modifier = Modifier
                    .width(300.dp)
                    .height(66.dp)
                    .focusRequester(rememberRequester(requesters, item.key))
                    .onFocusChanged { if (it.isFocused) onFocus(item) },
            ) {
                Row(Modifier.fillMaxSize().padding(7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(92.dp).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(Palette.glass)) {
                        rememberLocalImage(item.art, item.updated / 60_000L)?.let {
                            Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                        if (item.duration > 0) {
                            ProgressBar(
                                item.progress,
                                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 6.dp, vertical = 5.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Label(item.title, 14.sp, weight = FontWeight.SemiBold)
                        Label(item.subtitle.ifBlank { item.app }, 11.sp, color = Palette.muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReleaseRow(model: HomeModel, onFocus: (Release) -> Unit) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
    ) {
        items(model.releases, key = { it.id }) { release ->
            GlassSurface(
                onClick = { model.openRelease(release) },
                shape = RoundedCornerShape(18.dp),
                focusedScale = 1.05f,
                liquid = true,
                radius = 18.dp,
                modifier = Modifier.width(300.dp).height(66.dp).onFocusChanged { if (it.isFocused) onFocus(release) },
            ) {
                Row(Modifier.fillMaxSize().padding(7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(92.dp).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(Palette.glass)) {
                        rememberRemoteImage(release.backdropSmall, 300)?.let {
                            Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Label(release.title, 14.sp, weight = FontWeight.SemiBold)
                        Label("${release.provider} · ${release.kind}", 11.sp, color = Palette.muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRow(model: HomeModel, onFocus: (Tile) -> Unit) {
    val requesters = remember { HashMap<String, FocusRequester>() }
    val addRequester = remember { FocusRequester() }
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
    ) {
        items(model.pinned, key = { it.key }) { tile ->
            val moving = model.moving == tile.key
            GlassSurface(
                onClick = { model.launch(tile) },
                onLongClick = { model.menuFor = tile.key },
                shape = PillShape,
                selected = moving,
                liquid = true,
                radius = PILL_RADIUS,
                focusedScale = if (moving) 1.12f else 1.08f,
                modifier = Modifier
                    .focusRequester(rememberRequester(requesters, tile.key))
                    .onFocusChanged { if (it.isFocused) onFocus(tile) }
                    .onPreviewKeyEvent { event ->
                        if (!moving) return@onPreviewKeyEvent false
                        val down = event.type == KeyEventType.KeyDown
                        when (event.key) {
                            Key.DirectionLeft -> { if (down) model.move(tile.key, -1); true }
                            Key.DirectionRight -> { if (down) model.move(tile.key, 1); true }
                            Key.DirectionUp, Key.DirectionDown -> true
                            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                if (event.type == KeyEventType.KeyUp) model.finishMove()
                                true
                            }
                            else -> false
                        }
                    },
            ) {
                Row(
                    Modifier.padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppBadge(tile)
                    Label(tile.label, 14.sp, weight = FontWeight.Medium)
                }
            }
        }
        item(key = "all") {
            GlassSurface(
                onClick = { model.sheet = Sheet.AllApps },
                shape = PillShape,
                focusedScale = 1.08f,
                liquid = true,
                radius = PILL_RADIUS,
            ) {
                Row(
                    Modifier.padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(Modifier.size(32.dp).clip(CircleShape).background(Palette.glass), contentAlignment = Alignment.Center) {
                        Label("⋮⋮", 11.sp, color = Palette.muted)
                    }
                    Label("All apps", 14.sp, weight = FontWeight.Medium)
                }
            }
        }
        item(key = ADD_KEY) {
            GlassSurface(
                onClick = { model.sheet = Sheet.Add },
                shape = PillShape,
                focusedScale = 1.08f,
                liquid = true,
                radius = PILL_RADIUS,
                modifier = Modifier.focusRequester(addRequester),
            ) {
                Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    Label("+", 20.sp, weight = FontWeight.Light)
                }
            }
        }
    }
    LaunchedEffect(model.focusRequest) {
        val target = model.focusRequest.key
        if (target.isEmpty() || target.startsWith("watch:")) return@LaunchedEffect
        requestFocusWhenReady { if (target == ADD_KEY) addRequester else requesters[target] }
    }
}

@Composable
private fun AppBadge(tile: Tile) {
    val modifier = Modifier.size(32.dp).clip(CircleShape)
    when {
        tile.isPlayStation -> Box(
            modifier.background(Brush.linearGradient(listOf(Color(0xFF00439C), Color(0xFF00A3E8)))),
            contentAlignment = Alignment.Center,
        ) {
            Text("PS", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
        }
        tile.isInput -> Box(modifier.background(Palette.glass), contentAlignment = Alignment.Center) {
            Label("⎆", 14.sp, color = Palette.muted)
        }
        else -> {
            val icon = rememberIcon(tile)
            Box(modifier.background(Palette.glass), contentAlignment = Alignment.Center) {
                if (icon != null) Image(icon, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
        }
    }
}
