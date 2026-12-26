package io.github.glasstv.ui.home

import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.glasstv.HomeModel
import io.github.glasstv.Link
import io.github.glasstv.Sheet
import io.github.glasstv.weatherText
import io.github.glasstv.ui.kit.Bar
import io.github.glasstv.ui.kit.BarBadge
import io.github.glasstv.ui.kit.BarChip
import io.github.glasstv.ui.kit.Glyph
import io.github.glasstv.ui.kit.Icon
import io.github.glasstv.ui.kit.Txt
import io.github.glasstv.ui.kit.weatherGlyph
import io.github.glasstv.ui.theme.LocalTheme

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
            model.network?.let { network ->
                BarBadge {
                    when (network.link) {
                        Link.Wifi, Link.Ethernet -> Icon(
                            when (network.bars) {
                                1 -> Glyph.WifiLow
                                2 -> Glyph.WifiMid
                                else -> Glyph.WifiHigh
                            },
                            colors.text,
                            size = 18.dp,
                        )
                        Link.NoInternet, Link.Offline -> {
                            Icon(Glyph.WifiOff, colors.warning, size = 18.dp)
                            Txt(
                                theme.text(if (network.link == Link.Offline) "Offline" else "No internet"),
                                theme.type.label,
                                color = colors.warning,
                            )
                        }
                    }
                }
            }
            model.storage?.takeIf { it.low }?.let { storage ->
                val context = LocalContext.current
                BarBadge {
                    Icon(Glyph.Storage, colors.warning, size = 18.dp)
                    Txt(
                        theme.text("${Formatter.formatShortFileSize(context, storage.free)} free"),
                        theme.type.label,
                        color = colors.warning,
                    )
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
