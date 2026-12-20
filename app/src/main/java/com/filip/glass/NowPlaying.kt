package com.filip.glass

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

class MediaListener : NotificationListenerService() {
    private val handler = Handler(Looper.getMainLooper())
    private val tracked = HashMap<MediaSession.Token, Pair<MediaController, MediaController.Callback>>()
    private var manager: MediaSessionManager? = null
    private val tick = object : Runnable {
        override fun run() {
            tracked.values.forEach { (controller, _) ->
                if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) {
                    WatchHistory.record(this@MediaListener, controller)
                }
            }
            handler.postDelayed(this, 30_000L)
        }
    }
    private val sessionsChanged = MediaSessionManager.OnActiveSessionsChangedListener { track(it.orEmpty()) }

    override fun onListenerConnected() {
        WatchHistory.load(this)
        val sessions = getSystemService(MediaSessionManager::class.java)
        manager = sessions
        val component = ComponentName(this, MediaListener::class.java)
        runCatching {
            sessions.addOnActiveSessionsChangedListener(sessionsChanged, component, handler)
            track(sessions.getActiveSessions(component))
        }
        handler.removeCallbacks(tick)
        handler.postDelayed(tick, 30_000L)
    }

    override fun onListenerDisconnected() {
        handler.removeCallbacks(tick)
        runCatching { manager?.removeOnActiveSessionsChangedListener(sessionsChanged) }
        tracked.values.forEach { (controller, callback) -> controller.unregisterCallback(callback) }
        tracked.clear()
    }

    private fun track(controllers: List<MediaController>) {
        val active = controllers.associateBy { it.sessionToken }
        tracked.keys.filter { it !in active }.forEach { token ->
            tracked.remove(token)?.let { (controller, callback) ->
                WatchHistory.record(this, controller)
                controller.unregisterCallback(callback)
            }
        }
        active.forEach { (token, controller) ->
            if (token in tracked) return@forEach
            val callback = object : MediaController.Callback() {
                override fun onPlaybackStateChanged(state: PlaybackState?) {
                    if (state?.state != PlaybackState.STATE_PLAYING) WatchHistory.record(this@MediaListener, controller)
                }

                override fun onMetadataChanged(metadata: MediaMetadata?) {
                    WatchHistory.record(this@MediaListener, controller)
                }

                override fun onSessionDestroyed() {
                    tracked.remove(token)
                }
            }
            controller.registerCallback(callback, handler)
            tracked[token] = controller to callback
        }
    }
}

data class Track(
    val title: String,
    val artist: String,
    val source: String,
    val art: ImageBitmap?,
    val playing: Boolean,
)

class NowPlaying(private val context: Context) {
    var track by mutableStateOf<Track?>(null)
        private set

    private val manager = context.getSystemService(MediaSessionManager::class.java)
    private val listener = ComponentName(context, MediaListener::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var controller: MediaController? = null
    private var artSource: android.graphics.Bitmap? = null
    private var art: ImageBitmap? = null

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = refresh()
        override fun onPlaybackStateChanged(state: PlaybackState?) = refresh()
        override fun onSessionDestroyed() = select(sessions())
    }

    private val sessionsChanged = MediaSessionManager.OnActiveSessionsChangedListener {
        select(it.orEmpty())
    }

    fun start() {
        runCatching {
            manager.addOnActiveSessionsChangedListener(sessionsChanged, listener, handler)
            select(sessions())
        }
    }

    fun stop() {
        runCatching { manager.removeOnActiveSessionsChangedListener(sessionsChanged) }
        controller?.unregisterCallback(callback)
        controller = null
    }

    fun toggle() {
        val active = controller ?: return
        if (active.playbackState?.state == PlaybackState.STATE_PLAYING) {
            active.transportControls.pause()
        } else {
            active.transportControls.play()
        }
    }

    fun next() {
        controller?.transportControls?.skipToNext()
    }

    fun previous() {
        controller?.transportControls?.skipToPrevious()
    }

    private fun sessions(): List<MediaController> =
        runCatching { manager.getActiveSessions(listener) }.getOrDefault(emptyList())

    private fun select(sessions: List<MediaController>) {
        val next = sessions.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: sessions.firstOrNull()
        if (next?.sessionToken != controller?.sessionToken) {
            controller?.unregisterCallback(callback)
            controller = next
            next?.registerCallback(callback, handler)
        }
        refresh()
    }

    private fun refresh() {
        val active = controller
        val metadata = active?.metadata
        if (active == null || metadata == null) {
            track = null
            return
        }
        val bitmap = metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        if (bitmap !== artSource) {
            artSource = bitmap
            art = bitmap?.asImageBitmap()
        }
        track = Track(
            title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE).orEmpty(),
            artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE).orEmpty(),
            source = appLabel(active.packageName),
            art = art,
            playing = active.playbackState?.state == PlaybackState.STATE_PLAYING,
        )
    }

    private fun appLabel(packageName: String): String = runCatching {
        val packages = context.packageManager
        packages.getApplicationLabel(packages.getApplicationInfo(packageName, 0)).toString()
    }.getOrDefault(packageName)
}
