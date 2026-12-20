package com.filip.glass.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.tv.material3.Text
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme
import com.filip.glass.ADD_KEY
import com.filip.glass.HomeModel
import com.filip.glass.Layout
import com.filip.glass.Sheet
import com.filip.glass.Tile
import com.filip.glass.WidgetSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(model: HomeModel) {
    val theme = themeById(model.themeId)
    val density = LocalDensity.current
    MaterialTheme(colorScheme = darkColorScheme()) {
        CompositionLocalProvider(
            LocalDensity provides Density(density.density, density.fontScale * theme.textScale),
            LocalTheme provides theme,
            LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = theme.font),
        ) {
            Box(Modifier.fillMaxSize()) {
                Wallpaper(theme)
                if (model.layout == Layout.Spotlight) SpotlightBackdrop(model)
                when {
                    theme.terminal -> TilingScreen(model)
                    model.layout == Layout.Spotlight -> SpotlightScreen(model)
                    else -> Column(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 26.dp)) {
                        TopBar(model)
                        Spacer(Modifier.height(18.dp))
                        LayoutBody(model)
                    }
                }
            }
            model.menuFor?.let { TileMenu(model, it) }
            when (model.sheet) {
                Sheet.AllApps -> AppPicker(model, adding = false)
                Sheet.Add -> AppPicker(model, adding = true)
                Sheet.Settings -> SettingsSheet(model)
                Sheet.Weather -> WeatherSheet(model)
                null -> Unit
            }
        }
    }
}

@Composable
private fun TilingScreen(model: HomeModel) {
    Column(Modifier.fillMaxSize()) {
        Waybar(model)
        if (model.layout == Layout.Spotlight) {
            SpotlightScreen(model, Modifier.weight(1f))
        } else {
            Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp, vertical = Palette.gap)) {
                LayoutBody(model)
            }
        }
    }
}

@Composable
private fun ColumnScope.LayoutBody(model: HomeModel) {
    when (model.layout) {
        Layout.Dashboard -> Dashboard(model)
        Layout.Minimal -> AppGrid(model, columns = 5, modifier = Modifier.weight(1f))
        Layout.Sidebar -> Sidebar(model)
        Layout.Spotlight -> Unit
    }
}

@Composable
private fun TopBar(model: HomeModel) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Clock()
        Spacer(Modifier.weight(1f))
        if (model.layout == Layout.Minimal) {
            if (model.mediaSize != WidgetSize.Off) {
                MediaChip(model.nowPlaying)
                Spacer(Modifier.width(10.dp))
            }
            if (model.weatherSize != WidgetSize.Off) {
                WeatherChip(model.weather)
                Spacer(Modifier.width(18.dp))
            }
        }
        Pill("Apps") { model.sheet = Sheet.AllApps }
        Spacer(Modifier.width(10.dp))
        Pill("Settings") { model.sheet = Sheet.Settings }
    }
}

@Composable
private fun ColumnScope.Dashboard(model: HomeModel) {
    val weather = model.weatherSize != WidgetSize.Off
    val media = model.mediaSize != WidgetSize.Off
    if (weather || media) {
        val tiled = Palette.terminal
        Row(Modifier.height(148.dp), horizontalArrangement = Arrangement.spacedBy(Palette.gap)) {
            if (weather) {
                WeatherWidget(
                    model.weather,
                    model.weatherSize,
                    (if (tiled) Modifier.weight(widgetWidth(model.weatherSize).value) else Modifier.width(widgetWidth(model.weatherSize))).fillMaxHeight(),
                )
            }
            if (media) {
                MediaWidget(
                    model.nowPlaying,
                    model.mediaSize,
                    (if (tiled) Modifier.weight(widgetWidth(model.mediaSize).value) else Modifier.width(widgetWidth(model.mediaSize))).fillMaxHeight(),
                )
            }
        }
        Spacer(Modifier.height(Palette.space(20.dp)))
    }
    AppGrid(model, columns = 6, modifier = Modifier.weight(1f))
}

private fun widgetWidth(size: WidgetSize): Dp = if (size == WidgetSize.Large) 432.dp else 270.dp

@Composable
private fun ColumnScope.Sidebar(model: HomeModel) {
    val weather = model.weatherSize != WidgetSize.Off
    val media = model.mediaSize != WidgetSize.Off
    Row(Modifier.weight(1f)) {
        if (weather || media) {
            Column(Modifier.width(290.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(Palette.gap)) {
                if (weather) {
                    WeatherWidget(model.weather, model.weatherSize, Modifier.fillMaxWidth().weight(1f))
                }
                if (media) {
                    MediaWidget(model.nowPlaying, model.mediaSize, Modifier.fillMaxWidth().weight(1f))
                }
            }
            Spacer(Modifier.width(Palette.space(24.dp)))
        }
        AppGrid(model, columns = 4, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun AppGrid(model: HomeModel, columns: Int, modifier: Modifier) {
    val requesters = remember { HashMap<String, FocusRequester>() }
    val addRequester = remember { FocusRequester() }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val gap = Palette.gap
        val width = (maxWidth - gap * (columns - 1)) / columns
        val height = width * 9f / 16f
        val cells: List<Tile?> = model.pinned + null
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(gap),
        ) {
            cells.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { tile ->
                        if (tile == null) {
                            AddTile(width, height, addRequester) { model.sheet = Sheet.Add }
                        } else {
                            key(tile.key) {
                                TileView(
                                    tile = tile,
                                    width = width,
                                    height = height,
                                    moving = model.moving == tile.key,
                                    requester = rememberRequester(requesters, tile.key),
                                    onClick = { model.launch(tile) },
                                    onLongClick = { model.menuFor = tile.key },
                                    onMove = { offset -> model.move(tile.key, offset) },
                                    onMoveDone = model::finishMove,
                                    columns = columns,
                                )
                            }
                        }
                    }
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

private const val FOCUS_ATTEMPTS = 10

@Composable
fun rememberRequester(requesters: MutableMap<String, FocusRequester>, key: String): FocusRequester {
    val requester = remember(key) { FocusRequester() }
    DisposableEffect(key, requester) {
        requesters[key] = requester
        onDispose { if (requesters[key] === requester) requesters.remove(key) }
    }
    return requester
}

suspend fun requestFocusWhenReady(find: () -> FocusRequester?) {
    repeat(FOCUS_ATTEMPTS) {
        withFrameNanos { }
        val requester = find()
        if (requester != null && requester.tryRequestFocus()) return
    }
}

private fun FocusRequester.tryRequestFocus(): Boolean = try {
    requestFocus(FocusDirection.Enter)
} catch (_: IllegalStateException) {
    false
}

@Composable
private fun TileView(
    tile: Tile,
    width: Dp,
    height: Dp,
    moving: Boolean,
    requester: FocusRequester,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMove: (Int) -> Unit,
    onMoveDone: () -> Unit,
    columns: Int,
) {
    val art = rememberArt(tile)
    GlassSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        selected = moving,
        focusedScale = if (moving) 1.14f else 1.1f,
        modifier = Modifier
            .size(width, height)
            .focusRequester(requester)
            .onPreviewKeyEvent { event ->
                if (!moving) return@onPreviewKeyEvent false
                val down = event.type == KeyEventType.KeyDown
                when (event.key) {
                    Key.DirectionLeft -> { if (down) onMove(-1); true }
                    Key.DirectionRight -> { if (down) onMove(1); true }
                    Key.DirectionUp -> { if (down) onMove(-columns); true }
                    Key.DirectionDown -> { if (down) onMove(columns); true }
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        if (event.type == KeyEventType.KeyUp) onMoveDone()
                        true
                    }
                    else -> false
                }
            },
    ) {
        TileFace(tile, art)
    }
}

@Composable
fun TileFace(tile: Tile, art: Art?) {
    if (Palette.terminal) {
        WindowFace(tile.label) { WindowArt(tile, art) }
        return
    }
    if (tile.isPlayStation) {
        PlayStationFace(tile)
        return
    }
    if (tile.isInput) {
        InputFace(tile)
        return
    }
    if (art != null && art.banner) {
        Image(art.bitmap, tile.label, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        return
    }
    Column(
        Modifier.fillMaxSize().padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (art != null) Image(art.bitmap, null, Modifier.fillMaxHeight(0.5f).aspectRatio(1f))
        Spacer(Modifier.height(4.dp))
        Label(tile.label, 12.sp, weight = FontWeight.Medium)
    }
}

private val playStationBrush = Brush.linearGradient(
    listOf(Color(0xFF00439C), Color(0xFF0070D1), Color(0xFF00A3E8)),
)

@Composable
private fun PlayStationFace(tile: Tile) {
    BoxWithConstraints(Modifier.fillMaxSize().background(playStationBrush)) {
        val unit = maxHeight.value
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.1f),
                    radius = size.width * 0.6f,
                ),
                radius = size.width * 0.6f,
                center = Offset(size.width * 0.85f, size.height * 0.1f),
            )
        }
        Column(
            Modifier.fillMaxSize().padding(horizontal = (unit * 0.12f).dp, vertical = (unit * 0.1f).dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "PS5",
                color = Color.White,
                fontSize = (unit * 0.36f).sp,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                letterSpacing = (unit * 0.01f).sp,
            )
            Column {
                Label(tile.label, (unit * 0.13f).sp, weight = FontWeight.SemiBold)
                tile.port?.let { Label(it, (unit * 0.11f).sp, color = Color.White.copy(alpha = 0.75f)) }
            }
        }
    }
}

@Composable
private fun InputFace(tile: Tile) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val unit = maxHeight.value
        Column(
            Modifier.fillMaxSize().padding(horizontal = (unit * 0.12f).dp, vertical = (unit * 0.1f).dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Label("HDMI", (unit * 0.2f).sp, color = Palette.muted, weight = FontWeight.Bold)
            Column {
                Label(tile.label, (unit * 0.13f).sp, weight = FontWeight.SemiBold)
                tile.port?.let { Label(it, (unit * 0.11f).sp, color = Palette.muted) }
            }
        }
    }
}

@Composable
private fun WindowFace(label: String, art: @Composable BoxScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center, content = art)
        FocusLabel(
            label,
            13.5.sp,
            Modifier.fillMaxWidth().background(TokyoNight.bgDark).padding(horizontal = 4.dp, vertical = 3.dp),
            weight = FontWeight.Medium,
        )
    }
}

@Composable
private fun WindowArt(tile: Tile, art: Art?) {
    when {
        tile.isPlayStation -> Box(Modifier.fillMaxSize().background(playStationBrush), contentAlignment = Alignment.Center) {
            Text("PS5", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)
        }
        tile.isInput -> Label(tile.port?.lowercase() ?: "hdmi", 13.sp, color = Palette.muted, weight = FontWeight.Bold)
        art != null && art.banner -> Image(art.bitmap, tile.label, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        art != null -> Image(art.bitmap, tile.label, Modifier.fillMaxHeight(0.62f).aspectRatio(1f))
    }
}

@Composable
private fun AddTile(width: Dp, height: Dp, requester: FocusRequester, onClick: () -> Unit) {
    GlassSurface(
        onClick = onClick,
        focusedScale = 1.1f,
        modifier = Modifier.size(width, height).focusRequester(requester),
    ) {
        if (Palette.terminal) {
            WindowFace("Add") { Label("+", 24.sp, color = Palette.muted) }
            return@GlassSurface
        }
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Label("+", 28.sp, weight = FontWeight.Light)
            Label("Add", 12.sp, color = Palette.muted)
        }
    }
}

class Art(val bitmap: ImageBitmap, val banner: Boolean)

object ArtCache {
    private val cache = object : LruCache<String, Art>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Art): Int = value.bitmap.asAndroidBitmap().byteCount
    }

    fun get(key: String): Art? = cache.get(key)

    fun load(context: Context, tile: Tile): Art? {
        val component = tile.component ?: return null
        val packages = context.packageManager
        return runCatching {
            val info = packages.getActivityInfo(component, 0)
            val banner = info.loadBanner(packages)
            if (banner != null) {
                Art(banner.render(320, 180), banner = true)
            } else {
                Art(info.loadIcon(packages).render(144, 144), banner = false)
            }
        }.getOrNull()?.also { cache.put(tile.key, it) }
    }

    private fun Drawable.render(width: Int, height: Int): ImageBitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        setBounds(0, 0, width, height)
        draw(canvas)
        return bitmap.asImageBitmap()
    }
}

@Composable
fun rememberArt(tile: Tile): Art? {
    val context = LocalContext.current
    val art by produceState(ArtCache.get(tile.key), tile.key) {
        value = ArtCache.get(tile.key)
        if (value == null) value = withContext(Dispatchers.IO) { ArtCache.load(context, tile) }
    }
    return art
}
