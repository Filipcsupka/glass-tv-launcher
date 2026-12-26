package io.github.glasstv.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.glasstv.ADD_KEY
import io.github.glasstv.HomeModel
import io.github.glasstv.Release
import io.github.glasstv.Tile
import io.github.glasstv.WatchHistory
import io.github.glasstv.Watched
import io.github.glasstv.ui.kit.Ambient
import io.github.glasstv.ui.kit.AmbientArt
import io.github.glasstv.ui.kit.ArtSource
import io.github.glasstv.ui.kit.BrandArt
import io.github.glasstv.ui.kit.LocalArt
import io.github.glasstv.ui.kit.ProgressLine
import io.github.glasstv.ui.kit.RemoteArt
import io.github.glasstv.ui.kit.Txt
import io.github.glasstv.ui.theme.LocalTheme
import java.time.LocalTime
import java.time.format.DateTimeFormatter

sealed interface Hero {
    val key: String
    val art: ArtSource

    data object Idle : Hero {
        override val key: String get() = ""
        override val art: ArtSource get() = AmbientArt
    }

    data class Continue(val item: Watched, val tile: Tile?) : Hero {
        override val key: String get() = "watch:${item.key}"
        override val art: ArtSource
            get() = item.art?.let { if (item.localArt) LocalArt(it, item.updated / 60_000L) else RemoteArt(it) }
                ?: tile?.let { BrandArt(it) }
                ?: AmbientArt
    }

    data class Feature(val release: Release) : Hero {
        override val key: String get() = "release:${release.id}"
        override val art: ArtSource get() = RemoteArt(release.backdropLarge)
    }

    data class App(val tile: Tile, val release: Release?) : Hero {
        override val key: String get() = tile.key
        override val art: ArtSource get() = release?.let { RemoteArt(it.backdropLarge) } ?: BrandArt(tile)
    }

    data class Input(val tile: Tile) : Hero {
        override val key: String get() = tile.key
        override val art: ArtSource get() = BrandArt(tile)
    }
}

private val doneBy = DateTimeFormatter.ofPattern("HH:mm")

fun resolveHero(model: HomeModel, key: String?): Hero? {
    if (key == null || key == ALL_KEY || key == ADD_KEY) return Hero.Idle
    if (key.startsWith("watch:")) {
        val item = WatchHistory.shown.firstOrNull { "watch:${it.key}" == key } ?: return null
        return Hero.Continue(item, model.all.firstOrNull { it.key == "app:${item.packageName}" })
    }
    if (key.startsWith("release:")) {
        return model.releases.firstOrNull { "release:${it.id}" == key }?.let { Hero.Feature(it) }
    }
    val tile = model.all.firstOrNull { it.key == key } ?: return null
    if (tile.isInput) return Hero.Input(tile)
    val packageName = tile.component?.packageName
    return Hero.App(tile, model.releases.firstOrNull { it.packageName == packageName })
}

private fun slug(value: String): String = value.lowercase().replace(' ', '-')

@Composable
fun HeroText(hero: Hero, model: HomeModel, modifier: Modifier = Modifier) {
    val theme = LocalTheme.current
    val colors = theme.colors
    val type = theme.type
    val reveal = remember { Animatable(1f) }
    LaunchedEffect(hero.key) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(220))
    }
    Box(
        modifier.graphicsLayer {
            alpha = reveal.value
            translationY = (1f - reveal.value) * 10.dp.toPx()
        },
        contentAlignment = Alignment.BottomStart,
    ) {
        when (hero) {
            Hero.Idle -> Ambient(model.weather, model.pinned.size, model.all.size)
            is Hero.Continue -> Column {
                val item = hero.item
                Kicker(theme.kicker("Continue on ${item.app}", "resume ~/continue/${slug(item.app)}"))
                Txt(theme.text(item.title), type.display, maxLines = 2)
                if (item.subtitle.isNotBlank()) {
                    Txt(theme.text(item.subtitle), type.body, Modifier.padding(top = 6.dp), color = colors.muted)
                }
                if (item.duration > 0) {
                    Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        ProgressLine(item.progress, Modifier.width(200.dp))
                        Spacer(Modifier.width(14.dp))
                        val minutes = (item.remaining / 60_000L).coerceAtLeast(1)
                        val end = LocalTime.now().plusMinutes(minutes).format(doneBy)
                        Txt(theme.text("$minutes min left · done by $end"), type.label, color = colors.muted)
                    }
                }
            }
            is Hero.Feature -> Column {
                val release = hero.release
                Kicker(theme.kicker("New on ${release.provider}", "cat ~/new/${slug(release.provider)}"))
                Txt(theme.text(release.title), type.display, maxLines = 2)
                Txt(
                    theme.text(listOf(release.kind, release.year).filter { it.isNotBlank() }.joinToString(" · ")),
                    type.body.copy(fontWeight = FontWeight.Medium),
                    Modifier.padding(top = 6.dp),
                    color = colors.text,
                )
                if (release.overview.isNotBlank()) {
                    Txt(release.overview, type.body, Modifier.padding(top = 6.dp), color = colors.muted, maxLines = 2)
                }
            }
            is Hero.App -> Column {
                val tile = hero.tile
                val moving = model.moving == tile.key
                val release = hero.release?.takeUnless { moving }
                Kicker(
                    when {
                        moving -> theme.kicker("Moving", "mv ~/apps/${slug(tile.label)}")
                        release != null -> theme.kicker("New on ${tile.label}", "exec ~/apps/${slug(tile.label)}")
                        else -> theme.kicker("Open", "exec ~/apps/${slug(tile.label)}")
                    },
                )
                Txt(theme.text(release?.title ?: tile.label), type.display, maxLines = 2)
                if (release != null) {
                    Txt(
                        theme.text(listOf(release.kind, release.year).filter { it.isNotBlank() }.joinToString(" · ")),
                        type.body.copy(fontWeight = FontWeight.Medium),
                        Modifier.padding(top = 6.dp),
                        color = colors.text,
                    )
                }
                val open = if (release != null) "OK to open ${tile.label}" else "OK to open"
                Txt(
                    theme.text(
                        when {
                            moving -> "Left and right to reorder · OK to place"
                            model.pinned.any { it.key == tile.key } -> "$open · hold OK to move or remove"
                            else -> open
                        },
                    ),
                    type.body,
                    Modifier.padding(top = 6.dp),
                    color = colors.muted,
                )
            }
            is Hero.Input -> Column {
                val tile = hero.tile
                Kicker(theme.kicker("Switch to", "hdmi switch ${slug(theme.tileLabel(tile))}"))
                Txt(theme.text(if (tile.isPlayStation) "PlayStation 5" else tile.label), type.display, maxLines = 2)
                Txt(
                    theme.text(listOfNotNull(tile.port ?: tile.label, "OK to switch").joinToString(" · ")),
                    type.body,
                    Modifier.padding(top = 6.dp),
                    color = colors.muted,
                )
            }
        }
    }
}

@Composable
private fun Kicker(text: String) {
    val theme = LocalTheme.current
    Txt(
        text,
        theme.type.kicker,
        Modifier.padding(bottom = 6.dp),
        color = theme.colors.accent,
    )
}
