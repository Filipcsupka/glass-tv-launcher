package com.filip.glass.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.filip.glass.HomeModel
import com.filip.glass.Sheet
import com.filip.glass.ui.kit.Bar
import com.filip.glass.ui.kit.BarBadge
import com.filip.glass.ui.kit.BarChip
import com.filip.glass.ui.kit.Glyph
import com.filip.glass.ui.kit.Icon
import com.filip.glass.ui.kit.Txt
import com.filip.glass.ui.kit.weatherGlyph
import com.filip.glass.ui.theme.LocalTheme

@Composable
fun TopBar(model: HomeModel, state: HomeState, rows: Int, clock: Boolean, modifier: Modifier = Modifier) {
    val theme = LocalTheme.current
    val colors = theme.colors
    Bar(
        row = { state.row },
        rows = rows,
        clock = clock,
        modifier = modifier,
        weather = {
            model.weather?.let { weather ->
                BarChip({ model.sheet = Sheet.Weather }, Modifier.focusRequester(state.requester(WEATHER_KEY)), { state.anchored(WEATHER_KEY) }) {
                    Icon(weatherGlyph(weather.code, weather.day), colors.text, size = 18.dp)
                    Txt("${weather.temp}°", theme.type.label)
                }
            }
        },
        modules = {
            model.nowPlaying.track?.let { track ->
                BarChip({ model.sheet = Sheet.NowPlaying }, Modifier.focusRequester(state.requester(MEDIA_KEY)), { state.anchored(MEDIA_KEY) }) {
                    val art = track.art
                    if (art != null) {
                        Image(art, null, Modifier.size(22.dp).clip(theme.chipShape), contentScale = ContentScale.Crop)
                    } else {
                        Icon(Glyph.Note, colors.text, size = 18.dp)
                    }
                    Txt(theme.text(track.title), theme.type.label, Modifier.widthIn(max = 170.dp))
                    Icon(if (track.playing) Glyph.Pause else Glyph.Play, colors.muted, size = 14.dp)
                }
            }
            model.privacy?.let { privacy ->
                BarBadge {
                    val tone = if (privacy.clean) colors.positive else colors.warning
                    Icon(if (privacy.clean) Glyph.Shield else Glyph.ShieldAlert, tone, size = 18.dp)
                    Txt("${privacy.blocked}/${privacy.total}", theme.type.label, color = tone)
                }
            }
            BarChip({ model.sheet = Sheet.Settings }, Modifier.focusRequester(state.requester(SETTINGS_KEY)), { state.anchored(SETTINGS_KEY) }) {
                Icon(Glyph.Sliders, colors.text, size = 18.dp)
            }
        },
    )
}
