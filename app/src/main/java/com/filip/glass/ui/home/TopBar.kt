package com.filip.glass.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.filip.glass.HomeModel
import com.filip.glass.Sheet
import com.filip.glass.weatherText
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
                    Txt(theme.text(weatherText(weather.code)), theme.type.label, color = colors.muted)
                    Txt("${weather.max}° / ${weather.min}°", theme.type.label, color = colors.faint)
                    weather.days.firstOrNull()?.takeIf { it.rain >= 30 }?.let { today ->
                        Txt(theme.text("Rain ${today.rain}%"), theme.type.label, color = colors.accent)
                    }
                }
            }
        },
        modules = {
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
