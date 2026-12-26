package io.github.glasstv.ui.home

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.unit.dp
import io.github.glasstv.ADD_KEY
import io.github.glasstv.HomeModel
import io.github.glasstv.Release
import io.github.glasstv.Tile
import io.github.glasstv.WatchHistory
import io.github.glasstv.Watched
import io.github.glasstv.ui.kit.Backdrop
import io.github.glasstv.ui.kit.BackdropState
import io.github.glasstv.ui.kit.LocalBackdrop
import io.github.glasstv.ui.kit.requestFocusWhenReady
import io.github.glasstv.ui.sheets.Overlay
import io.github.glasstv.ui.theme.AmbientStyle
import io.github.glasstv.ui.theme.LocalTheme
import io.github.glasstv.ui.theme.Safe
import io.github.glasstv.ui.theme.SurfaceStyle
import io.github.glasstv.ui.theme.themeById
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

const val ALL_KEY = "all"
const val BAR_PREFIX = "bar:"
const val WEATHER_KEY = BAR_PREFIX + "weather"
const val SETTINGS_KEY = BAR_PREFIX + "settings"

sealed interface Section {
    val id: String
    val keys: List<String>

    data class Continue(val items: List<Watched>) : Section {
        override val id: String get() = "continue"
        override val keys: List<String> = items.map { "watch:${it.key}" }
    }

    data class Fresh(val releases: List<Release>) : Section {
        override val id: String get() = "new"
        override val keys: List<String> = releases.map { "release:${it.id}" }
    }

    data class Apps(val tiles: List<Tile>) : Section {
        override val id: String get() = "apps"
        override val keys: List<String> = tiles.map { it.key } + ALL_KEY + ADD_KEY
    }

    data class Inputs(val tiles: List<Tile>) : Section {
        override val id: String get() = "inputs"
        override val keys: List<String> = tiles.map { it.key }
    }
}

@Stable
class HomeState {
    private val requesters = HashMap<String, FocusRequester>()
    private val lists = HashMap<String, LazyListState>()
    private val remembered = HashMap<String, String>()
    private var handled = -1
    private var anchor: String? = null
    private var held: String? = null
    private var focusedRow: List<String> = emptyList()
    var sections: List<Section> = emptyList()
    var bar: List<String> = emptyList()
    var hero: Hero = Hero.Idle
    var aim: String? = null
    var restoring = false
    var focusedKey by mutableStateOf<String?>(null)
    var heroKey by mutableStateOf<String?>(null)
    var row by mutableIntStateOf(0)

    fun requester(key: String): FocusRequester = requesters.getOrPut(key) { FocusRequester() }

    fun list(id: String): LazyListState = lists.getOrPut(id) { LazyListState() }

    fun anchored(key: String) {
        val current = focusedKey
        if (anchor != null || current == null || sections.any { current in it.keys }) anchor = key
    }

    fun hold(covered: Boolean) {
        if (!covered) return
        restoring = true
        if (held == null) held = anchor ?: focusedKey
    }

    fun blocked(covered: Boolean): Boolean = covered || (restoring && aim == null)

    fun focused(key: String, index: Int) {
        anchor = null
        focusedKey = key
        row = index
        sections.getOrNull(index)?.let {
            remembered[it.id] = key
            focusedRow = it.keys
        }
    }

    private fun neighbour(key: String, known: Set<String>): String? {
        val index = focusedRow.indexOf(key)
        if (index < 0) return null
        for (distance in 1 until focusedRow.size) {
            focusedRow.getOrNull(index + distance)?.takeIf { it in known }?.let { return it }
            focusedRow.getOrNull(index - distance)?.takeIf { it in known }?.let { return it }
        }
        return null
    }

    fun entry(section: Section): FocusRequester {
        val keys = section.keys
        aim?.takeIf { it in keys }?.let { return requester(it) }
        val wanted = remembered[section.id]?.takeIf { it in keys } ?: keys.first()
        val visible = list(section.id).layoutInfo.visibleItemsInfo
        val index = keys.indexOf(wanted)
        if (visible.isEmpty() || visible.any { it.index == index }) return requester(wanted)
        val shown = visible.firstOrNull { it.offset >= 0 } ?: visible.first()
        return requester(keys[shown.index.coerceIn(keys.indices)])
    }

    suspend fun rewind(sequence: Int) {
        if (sequence == handled) return
        lists.values.toList().forEach { it.scrollToItem(0) }
    }

    fun landed(sequence: Int) {
        handled = sequence
        held = null
    }

    fun target(requested: String, sequence: Int, fallback: String): String? {
        val fresh = sequence != handled && requested.isNotEmpty()
        if (fresh) remembered.clear()
        val known = sections.flatMapTo(HashSet()) { it.keys }
        val start = fallback.takeIf { it in known } ?: sections.firstOrNull()?.keys?.firstOrNull()
        val last = focusedKey
        if (last != null && last !in known) {
            val next = neighbour(last, known) ?: start
            focusedKey = next
            heroKey = next
        }
        val wanted = (if (fresh) requested else held ?: anchor ?: focusedKey) ?: return null
        if (wanted in known || wanted in bar) return wanted
        return (if (wanted.startsWith(BAR_PREFIX)) bar.lastOrNull() else focusedKey) ?: start
    }

    suspend fun reveal(key: String) {
        sections.forEach { section ->
            val position = section.keys.indexOf(key)
            if (position < 0) return@forEach
            val list = list(section.id)
            if (list.layoutInfo.visibleItemsInfo.none { it.index == position && it.offset >= 0 }) list.scrollToItem(position)
        }
    }
}

@Composable
fun HomeScreen(model: HomeModel) {
    val theme = themeById(model.themeId)
    val backdrop = remember { BackdropState() }
    val state = remember { HomeState() }
    val watching = WatchHistory.shown
    val sections = remember(watching, model.releases, model.pinned, model.all) {
        val pinnedKeys = model.pinned.mapTo(HashSet()) { it.key }
        val inputs = model.all.filter { it.isInput && it.key !in pinnedKeys }
        buildList {
            if (watching.isNotEmpty()) add(Section.Continue(watching))
            add(Section.Apps(model.pinned))
            if (model.releases.isNotEmpty()) add(Section.Fresh(model.releases))
            if (inputs.isNotEmpty()) add(Section.Inputs(inputs))
        }
    }
    state.sections = sections
    val forecast = model.weather != null
    val bar = remember(forecast) {
        buildList {
            if (forecast) add(WEATHER_KEY)
            add(SETTINGS_KEY)
        }
    }
    state.bar = bar
    val covered = model.sheet != null || model.menuFor != null
    val seeThrough = covered && theme.surface == SurfaceStyle.Glass
    state.hold(covered)
    val hero = resolveHero(model, state.heroKey) ?: state.hero
    state.hero = hero

    LaunchedEffect(state) {
        snapshotFlow { state.focusedKey }.collectLatest { key ->
            if (state.heroKey != null) delay(250)
            state.heroKey = key
        }
    }
    LaunchedEffect(covered, model.focusRequest, sections, bar) {
        if (covered) return@LaunchedEffect
        val request = model.focusRequest
        if (request.rewind) state.rewind(request.sequence)
        val key = state.target(request.key, request.sequence, model.initialFocus())
        if (key == null) {
            state.restoring = false
            return@LaunchedEffect
        }
        state.reveal(key)
        state.aim = key
        try {
            if (requestFocusWhenReady { state.requester(key) }) state.landed(request.sequence)
        } finally {
            state.aim = null
            state.restoring = false
        }
    }

    CompositionLocalProvider(LocalTheme provides theme, LocalBackdrop provides backdrop) {
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .then(if (seeThrough) Modifier.blur(24.dp) else Modifier)
                    .drawWithContent { if (!covered || seeThrough) drawContent() }
                    .focusProperties { onEnter = { if (state.blocked(covered)) cancelFocusChange() } }
                    .focusGroup(),
            ) {
                Backdrop(hero.art, backdrop)
                TopBar(
                    model,
                    state,
                    sections.size,
                    theme.ambient != AmbientStyle.Clock || hero != Hero.Idle,
                    Modifier.padding(horizontal = Safe.horizontal).padding(top = Safe.vertical),
                )
                HeroText(
                    hero,
                    model,
                    Modifier
                        .align(Alignment.TopStart)
                        .padding(start = Safe.horizontal, top = 72.dp)
                        .size(470.dp, 200.dp),
                )
                Rows(
                    model,
                    state,
                    sections,
                    Modifier.align(Alignment.BottomStart).fillMaxWidth().height(266.dp),
                )
            }
            if (covered) Overlay(model)
        }
    }
}
