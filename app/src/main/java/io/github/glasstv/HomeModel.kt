package io.github.glasstv

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.tv.TvInputManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

enum class Sheet { AllApps, Add, Settings, Weather }

data class FocusRequest(val key: String, val sequence: Int, val rewind: Boolean = false)

const val ADD_KEY = "+"

class HomeModel(private val context: Context) {
    private val store = Store(context)
    private val catalog = Catalog(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var refreshJob: Job? = null
    private var catalogJob: Job? = null
    private var loaded = false
    private val releasesLock = Mutex()
    private val weatherLock = Mutex()
    private val inputs = context.getSystemService(TvInputManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val inputCallback = object : TvInputManager.TvInputCallback() {
        override fun onInputAdded(inputId: String) = reloadCatalog()
        override fun onInputRemoved(inputId: String) = reloadCatalog()
        override fun onInputUpdated(inputId: String) = reloadCatalog()
    }
    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = reloadCatalog()
    }
    private val networkWatch = NetworkWatch(context, handler) { next ->
        val reconnected = next.online && network?.online == false
        network = next
        if (reconnected && resumed) scope.launch { refreshWeather() }
    }

    var all by mutableStateOf<List<Tile>>(emptyList())
        private set
    var pinned by mutableStateOf<List<Tile>>(emptyList())
        private set
    var themeId by mutableStateOf(store.theme)
        private set
    private var resumed = false
    var weather by mutableStateOf(store.weatherJson?.let(WeatherApi::parse))
        private set
    var releases by mutableStateOf<List<Release>>(emptyList())
        private set
    var privacy by mutableStateOf<Privacy?>(null)
        private set
    var network by mutableStateOf<Network?>(null)
        private set
    var storage by mutableStateOf<Storage?>(null)
        private set
    var sheet by mutableStateOf<Sheet?>(null)
    var menuFor by mutableStateOf<String?>(null)
    var moving by mutableStateOf<String?>(null)
        private set
    var focusRequest by mutableStateOf(FocusRequest("", 0))
        private set

    private val restored = scope.launch {
        val cached = withContext(Dispatchers.Default) { store.releasesJson?.let(Releases::decode).orEmpty() }
        if (releases.isEmpty()) releases = cached
    }

    fun resume() {
        resumed = true
        catalogJob?.cancel()
        refreshJob?.cancel()
        scope.launch { privacy = withContext(Dispatchers.IO) { Privacy.read(context) } }
        scope.launch { storage = withContext(Dispatchers.IO) { Storage.read() } }
        networkWatch.start()
        scope.launch { WatchNext.publish(withContext(Dispatchers.IO) { WatchNext.read(context) }) }
        refreshJob = scope.launch {
            WatchHistory.awaitLoaded(context)
            restored.join()
            loadCatalog()
            while (isActive) {
                refreshWeather()
                refreshReleases()
                delay(10.minutes)
            }
        }
        inputs?.registerCallback(inputCallback, handler)
        context.registerReceiver(
            packageReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_CHANGED)
                addDataScheme("package")
            },
        )
    }

    fun pause() {
        if (!resumed) return
        resumed = false
        refreshJob?.cancel()
        catalogJob?.cancel()
        inputs?.unregisterCallback(inputCallback)
        networkWatch.stop()
        context.unregisterReceiver(packageReceiver)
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
        focus(initialFocus(), rewind = true)
    }

    fun launch(tile: Tile) {
        start(tile.intent())
    }

    fun openPackage(packageName: String) {
        all.firstOrNull { it.key == "app:$packageName" }?.let(::launch)
    }

    fun openWatched(item: Watched) {
        val live = Resume.liveSession(context, item)
        if (live != null) {
            if (!Resume.show(context, live)) openPackage(item.packageName)
            live.transportControls.play()
            return
        }
        val intent = item.link?.let { WatchNext.intent(it, item.packageName) }
        if (intent != null && start(intent)) return
        openPackage(item.packageName)
    }

    fun forgetWatched(key: String) {
        val keys = WatchHistory.shown.map { it.key }
        val index = keys.indexOf(key)
        if (index < 0) return
        val remaining = keys - key
        if (WatchNext.isTv(key)) WatchNext.hide(context, key) else WatchHistory.forget(context, key)
        val neighbour = remaining.getOrNull(index) ?: remaining.getOrNull(index - 1)
        focus(neighbour?.let { "watch:$it" } ?: initialFocus())
    }

    fun openRelease(release: Release) {
        all.firstOrNull { it.key == "app:${release.packageName}" }?.let(::launch)
    }

    fun openSettings() {
        start(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openStockHome() {
        HomeKeys.stockAllowed = true
        start(
            Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .setComponent(ComponentName(STOCK_PACKAGE, "$STOCK_PACKAGE.home.HomeActivity"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun togglePin(key: String) {
        val keys = storedKeys()
        save(if (key in keys) keys - key else keys + key)
    }

    fun unpin(key: String) {
        val visible = pinned.map { it.key }
        val index = visible.indexOf(key)
        if (index < 0) return
        val remaining = visible - key
        menuFor = null
        save(storedKeys() - key)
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
        val keys = storedKeys()
        val resolved = all.mapTo(HashSet()) { it.key }
        val visible = keys.filter { it in resolved }.toMutableList()
        val from = visible.indexOf(key)
        if (from < 0) return
        val to = (from + offset).coerceIn(0, visible.lastIndex)
        if (to == from) return
        visible.add(to, visible.removeAt(from))
        val order = visible.iterator()
        save(keys.map { if (it in resolved) order.next() else it })
        focus(key)
    }

    fun updateTheme(id: String) {
        themeId = id
        store.theme = id
    }

    private fun storedKeys(): List<String> = store.pinned ?: Defaults.order(all)

    private fun reloadCatalog() {
        catalogJob?.cancel()
        catalogJob = scope.launch {
            loadCatalog()
            refreshReleases()
        }
    }

    private suspend fun loadCatalog() {
        val tiles = withContext(Dispatchers.IO) { catalog.load() }
        val byKey = tiles.associateBy { it.key }
        all = tiles
        pinned = storedKeys().mapNotNull { byKey[it] }
        if (!loaded) {
            loaded = true
            focus(initialFocus())
        }
    }

    private fun save(keys: List<String>) {
        val byKey = all.associateBy { it.key }
        pinned = keys.mapNotNull { byKey[it] }
        store.pinned = keys
    }

    fun initialFocus(): String {
        WatchHistory.shown.firstOrNull()?.let { return "watch:${it.key}" }
        return pinned.firstOrNull()?.key ?: ADD_KEY
    }

    private fun focus(key: String, rewind: Boolean = false) {
        focusRequest = FocusRequest(key, focusRequest.sequence + 1, rewind)
    }

    private fun start(intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: RuntimeException) {
        false
    }

    private suspend fun refreshWeather(): Unit = weatherLock.withLock {
        val age = System.currentTimeMillis() - store.weatherTime
        val sameSource = store.weatherSource == WeatherApi.ENDPOINT
        if (age in 0 until 25.minutes.inWholeMilliseconds && sameSource && weather != null) return
        val (json, parsed) = withContext(Dispatchers.IO) {
            val json = WeatherApi.fetch()
            json to json?.let(WeatherApi::parse)
        }
        if (json == null || parsed == null) return
        weather = parsed
        store.weatherJson = json
        store.weatherSource = WeatherApi.ENDPOINT
        store.weatherTime = System.currentTimeMillis()
    }

    private suspend fun refreshReleases() {
        if (!Releases.enabled || !loaded) return
        releasesLock.withLock {
            val installed = all.mapNotNull { it.component?.packageName }.toSet()
            val providers = Releases.available(installed)
            val age = System.currentTimeMillis() - store.releasesTime
            if (age in 0 until 6.hours.inWholeMilliseconds && store.releasesProviders == providers) return
            releases = releases.filter { it.packageName in providers }
            val (fetched, json) = withContext(Dispatchers.IO) {
                val fetched = Releases.fetch(installed)
                fetched to fetched?.let(Releases::encode)
            }
            if (fetched == null || json == null) return
            releases = fetched
            store.releasesJson = json
            store.releasesProviders = providers
            store.releasesTime = System.currentTimeMillis()
        }
    }

    companion object {
        const val STOCK_PACKAGE = "com.google.android.apps.tv.launcherx"
    }
}
