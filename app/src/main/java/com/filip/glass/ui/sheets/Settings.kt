package com.filip.glass.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.filip.glass.HomeModel
import com.filip.glass.ui.kit.ArtCard
import com.filip.glass.ui.kit.CardLabel
import com.filip.glass.ui.kit.CheckBadge
import com.filip.glass.ui.kit.Glyph
import com.filip.glass.ui.kit.Pressable
import com.filip.glass.ui.kit.Sheet
import com.filip.glass.ui.kit.TextChip
import com.filip.glass.ui.kit.ThemePreview
import com.filip.glass.ui.kit.Txt
import com.filip.glass.ui.theme.LocalTheme
import com.filip.glass.ui.theme.Themes

private val previewWidth = 258.dp
private val previewHeight = 145.dp

@Composable
fun SettingsSheet(model: HomeModel) {
    val theme = LocalTheme.current
    val current = remember { FocusRequester() }
    Sheet("Settings", "settings", Modifier.width(600.dp)) {
        Txt(theme.text("Theme"), theme.type.title, color = theme.colors.muted)
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Themes.forEach { option ->
                val selected = option.id == theme.id
                Pressable(
                    onClick = { model.updateTheme(option.id) },
                    modifier = if (selected) Modifier.focusRequester(current) else Modifier,
                ) { focus ->
                    Column(Modifier.width(previewWidth)) {
                        ArtCard(null, focus, Modifier.size(previewWidth, previewHeight), selected = selected) {
                            ThemePreview(option, Modifier.fillMaxSize())
                            if (selected) CheckBadge(Modifier.align(Alignment.TopEnd).padding(10.dp))
                        }
                        CardLabel(option.name, focus, previewHeight)
                    }
                }
            }
        }
        Spacer(Modifier.height(26.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextChip(
                "Android settings",
                {
                    model.sheet = null
                    model.openSettings()
                },
                glyph = Glyph.Sliders,
            )
            TextChip(
                "Google TV home",
                {
                    model.sheet = null
                    model.openStockHome()
                },
                glyph = Glyph.Home,
            )
        }
        Spacer(Modifier.height(22.dp))
        Txt(
            theme.text(
                "Weather by Open-Meteo.com (CC BY 4.0) · New releases by TMDB · " +
                    "Streaming availability by JustWatch",
            ),
            theme.type.label,
            color = theme.colors.faint,
            maxLines = 2,
        )
    }
    FocusOnOpen(current)
}
