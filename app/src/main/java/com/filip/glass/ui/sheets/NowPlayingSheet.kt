package com.filip.glass.ui.sheets

import androidx.compose.foundation.Image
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.filip.glass.HomeModel
import com.filip.glass.Sheet as HomeSheet
import com.filip.glass.ui.kit.Chip
import com.filip.glass.ui.kit.Glyph
import com.filip.glass.ui.kit.Icon
import com.filip.glass.ui.kit.Sheet
import com.filip.glass.ui.kit.Surface
import com.filip.glass.ui.kit.Txt
import com.filip.glass.ui.theme.LocalTheme

@Composable
fun NowPlayingSheet(model: HomeModel) {
    val theme = LocalTheme.current
    val colors = theme.colors
    val track = model.nowPlaying.track
    if (track == null) {
        LaunchedEffect(Unit) { if (model.sheet == HomeSheet.NowPlaying) model.sheet = null }
        return
    }
    val toggle = remember { FocusRequester() }
    Sheet("Now playing", "now-playing", Modifier.width(560.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(Modifier.size(148.dp), clip = true, alignment = Alignment.Center) {
                val art = track.art
                if (art != null) {
                    Image(art, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Icon(Glyph.Note, colors.muted, size = 48.dp)
                }
            }
            Spacer(Modifier.width(24.dp))
            Column {
                Txt(theme.text(track.source), theme.type.kicker, color = colors.accent)
                Txt(theme.text(track.title), theme.type.headline, Modifier.padding(top = 6.dp), maxLines = 2)
                if (track.artist.isNotBlank()) {
                    Txt(theme.text(track.artist), theme.type.body, Modifier.padding(top = 4.dp), color = colors.muted)
                }
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Chip({ model.nowPlaying.previous() }) { Icon(Glyph.Previous, colors.text, size = 18.dp) }
                    Chip({ model.nowPlaying.toggle() }, Modifier.focusRequester(toggle)) {
                        Icon(if (track.playing) Glyph.Pause else Glyph.Play, colors.text, size = 18.dp)
                    }
                    Chip({ model.nowPlaying.next() }) { Icon(Glyph.Next, colors.text, size = 18.dp) }
                }
            }
        }
    }
    FocusOnOpen(toggle)
}
