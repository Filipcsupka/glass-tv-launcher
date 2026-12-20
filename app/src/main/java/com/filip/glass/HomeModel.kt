package com.filip.glass

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

enum class Sheet { AllApps, Add, Settings, Weather }

data class FocusRequest(val key: String, val sequence: Int)

const val ADD_KEY = "+"

class HomeModel(private val context: Context) {
    private val store = Store(context)
    private val catalog = Catalog(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var weatherJob: Job? = null
    private var loaded = false

    val nowPlaying = NowPlaying(context)

    var all by mutableStateOf<List<Tile>>(emptyList())
        private set
    var pinned by mutableStateOf<List<Tile>>(emptyList())
        private set
    var layout by mutableStateOf(store.layout)
        private set
    var weatherSize by mutableStateOf(store.weatherSize)
        private set
    var mediaSize by mutableStateOf(store.mediaSize)
        private set
    var themeId by mutableStateOf(store.theme)
        private set
    var effects by mutableStateOf(store.effects)
        private set
    var resumed by mutableStateOf(false)
        private set
    var heroKey by mutableStateOf<String?>(null)
    var heroColor by mutableStateOf<Color?>(null)
    var weather by mutableStateOf(store.weatherJson?.let(WeatherApi::parse))
        private set
    var releases by mutableStateOf(store.releasesJson?.let(Releases::decode).orEmpty())
        private set
    var sheet by mutableStateOf<Sheet?>(null)
    var menuFor by mutableStateOf<String?>(null)
    var moving by mutableStateOf<String?>(null)
        private set
    var focusRequest by mutableStateOf(FocusRequest("", 0))
        private set

    fun resume() {
        resumed = true
        WatchHistory.load(context)
        scope.launch {
            val tiles = withContext(Dispatchers.IO) { catalog.load() }
            val byKey = tiles.associateBy { it.key }
            all = tiles
            pinned = (store.pinned ?: Defaults.order(tiles)).mapNotNull { byKey[it] }
            if (!loaded) {
                loaded = true
                focus(initialFocus())
            }
            refreshReleases()
        }
        nowPlaying.start()
        weatherJob?.cancel()
        weatherJob = scope.launch {
            while (isActive) {
                refreshWeather()
                refreshReleases()
                delay(10.minutes)
            }
        }
    }

    fun pause() {
        resumed = false
        weatherJob?.cancel()
        nowPlaying.stop()
    }

    fun close() {
        pause()
        scope.cancel()
    }

    fun back() {
        when {
            moving != null -> moving = null
            menuFor != null -> menuFor = null
            sheet != null -> sheet = null
        }
    }

    fun home() {
        moving = null
        menuFor = null
        sheet = null
        focus(initialFocus())
    }

    fun launch(tile: Tile) {
        start(tile.intent())
    }

    fun openPackage(packageName: String) {
        all.firstOrNull { it.key == "app:$packageName" }?.let(::launch)
    }

    fun forgetWatched(key: String) {
        WatchHistory.forget(context, key)
    }

    fun openRelease(release: Release) {
        all.firstOrNull { it.key == "app:${release.packageName}" }?.let(::launch)
    }

    fun openSettings() {
        start(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openStockHome() {
        start(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .setComponent(ComponentName(STOCK_PACKAGE, "$STOCK_PACKAGE.home.HomeActivity"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun togglePin(key: String) {
        val keys = pinned.map { it.key }
        save(if (key in keys) keys - key else keys + key)
    }

    fun unpin(key: String) {
        val keys = pinned.map { it.key }
        val index = keys.indexOf(key)
        if (index < 0) return
        val remaining = keys - key
        menuFor = null
        save(remaining)
        focus(remaining.getOrNull(index) ?: remaining.getOrNull(index - 1) ?: ADD_KEY)
    }

    fun startMove(key: String) {
        menuFor = null
        moving = key
        focus(key)
    }

    fun finishMove() {
        moving = null
    }

    fun move(key: String, offset: Int) {
        val keys = pinned.map { it.key }.toMutableList()
        val from = keys.indexOf(key)
        if (from < 0) return
        val to = (from + offset).coerceIn(0, keys.lastIndex)
        if (to == from) return
        keys.add(to, keys.removeAt(from))
        save(keys)
        focus(key)
    }

    fun updateLayout(value: Layout) {
        layout = value
        store.layout = value
    }

    fun updateEffects(value: Effects) {
        effects = value
        store.effects = value
    }

    fun updateTheme(id: String) {
        themeId = id
        store.theme = id
    }

    fun updateWeatherSize(value: WidgetSize) {
        weatherSize = value
        store.weatherSize = value
    }

    fun updateMediaSize(value: WidgetSize) {
        mediaSize = value
        store.mediaSize = value
    }

    private fun save(keys: List<String>) {
        val byKey = all.associateBy { it.key }
        pinned = keys.mapNotNull { byKey[it] }
        store.pinned = keys
    }

    private fun initialFocus(): String {
        val watched = WatchHistory.items.firstOrNull()
        if (layout == Layout.Spotlight && watched != null) return "watch:${watched.key}"
        return pinned.firstOrNull()?.key ?: ADD_KEY
    }

    private fun focus(key: String) {
        focusRequest = FocusRequest(key, focusRequest.sequence + 1)
    }

    private fun start(intent: Intent) {
        runCatching { context.startActivity(intent) }
    }

    private suspend fun refreshWeather() {
        val fresh = System.currentTimeMillis() - store.weatherTime < 25.minutes.inWholeMilliseconds
        if (fresh && weather != null) return
        val json = withContext(Dispatchers.IO) { WeatherApi.fetch() } ?: return
        val parsed = WeatherApi.parse(json) ?: return
        weather = parsed
        store.weatherJson = json
        store.weatherTime = System.currentTimeMillis()
    }

    private suspend fun refreshReleases() {
        if (!Releases.enabled) return
        val fresh = System.currentTimeMillis() - store.releasesTime < 6.hours.inWholeMilliseconds
        if (fresh && releases.isNotEmpty()) return
        val installed = all.mapNotNull { it.component?.packageName }.toSet()
        if (installed.isEmpty()) return
        val fetched = withContext(Dispatchers.IO) { Releases.fetch(installed) } ?: return
        releases = fetched
        store.releasesJson = Releases.encode(fetched)
        store.releasesTime = System.currentTimeMillis()
    }

    private companion object {
        const val STOCK_PACKAGE = "com.google.android.apps.tv.launcherx"
    }
}
