package com.filip.glass.ui.sheets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import com.filip.glass.HomeModel
import com.filip.glass.Sheet
import com.filip.glass.ui.kit.Scrim
import com.filip.glass.ui.kit.requestFocusWhenReady

@Composable
fun Overlay(model: HomeModel) {
    BackHandler { model.back() }
    Scrim(Modifier.focusProperties { onExit = { cancelFocusChange() } }.focusGroup()) {
        val menu = model.menuFor
        if (menu != null) {
            TileMenu(model, menu)
        } else {
            when (model.sheet) {
                Sheet.AllApps -> AppPicker(model, adding = false)
                Sheet.Add -> AppPicker(model, adding = true)
                Sheet.Settings -> SettingsSheet(model)
                Sheet.Weather -> WeatherSheet(model)
                Sheet.NowPlaying -> NowPlayingSheet(model)
                null -> Unit
            }
        }
    }
}

@Composable
fun FocusOnOpen(requester: FocusRequester) {
    LaunchedEffect(requester) { requestFocusWhenReady { requester } }
}
