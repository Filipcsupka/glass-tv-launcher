package com.filip.glass

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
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
import java.util.concurrent.Executors
import kotlin.math.max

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
        try {
            sessions.addOnActiveSessionsChangedListener(sessionsChanged, component, handler)
            track(sessions.getActiveSessions(component))
        } catch (_: RuntimeException) {
        }
        handler.removeCallbacks(tick)
        handler.postDelayed(tick, 30_000L)
    }

    override fun onListenerDisconnected() {
        handler.removeCallbacks(tick)
        try {
            manager?.removeOnActiveSessionsChangedListener(sessionsChanged)
        } catch (_: RuntimeException) {
        }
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
    private var art: ImageBitmap? = null
    private val worker = Executors.newSingleThreadExecutor()
    private var closed = false
    private var artSource: Bitmap? = null
    private val labels = HashMap<String, String>()

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = refresh()
        override fun onPlaybackStateChanged(state: PlaybackState?) = refresh()
        override fun onSessionDestroyed() = select(sessions())
    }

    private val sessionsChanged = MediaSessionManager.OnActiveSessionsChangedListener {
        select(it.orEmpty())
    }

    fun start() {
        try {
            manager.addOnActiveSessionsChangedListener(sessionsChanged, listener, handler)
            select(sessions())
        } catch (_: RuntimeException) {
        }
    }

    fun stop() {
        try {
            manager.removeOnActiveSessionsChangedListener(sessionsChanged)
        } catch (_: RuntimeException) {
        }
        controller?.unregisterCallback(callback)
        controller = null
    }

    fun close() {
        closed = true
        stop()
        handler.removeCallbacksAndMessages(null)
        worker.shutdownNow()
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
        if (active == null) {
            track = null
            return
        }
        if (closed) return
        worker.execute {
            val metadata = runCatching { active.metadata }.getOrNull()
            if (metadata == null) {
                handler.post { if (controller === active) track = null }
                return@execute
            }
            val bitmap = metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
                ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            val previous = artSource
            val sameArt = bitmap === previous ||
                (bitmap != null && previous != null && runCatching { bitmap.sameAs(previous) }.getOrDefault(false))
            if (!sameArt) {
                artSource = bitmap
                art = bitmap?.let { runCatching { thumbnail(it) }.getOrNull() }
            }
            val next = Track(
                title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE).orEmpty(),
                artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE).orEmpty(),
                source = labels.getOrPut(active.packageName) { appLabel(active.packageName) },
                art = art,
                playing = runCatching { active.playbackState?.state }.getOrNull() == PlaybackState.STATE_PLAYING,
            )
            handler.post { if (!closed && controller === active) track = next }
        }
    }

    private fun thumbnail(bitmap: Bitmap): ImageBitmap {
        val scale = ART_SIZE / max(bitmap.width, bitmap.height).toFloat()
        if (scale >= 1f) return bitmap.asImageBitmap()
        val width = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val height = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true).asImageBitmap()
    }

    private fun appLabel(packageName: String): String = runCatching {
        val packages = context.packageManager
        packages.getApplicationLabel(packages.getApplicationInfo(packageName, 0)).toString()
    }.getOrDefault(packageName)

    private companion object {
        const val ART_SIZE = 320f
    }
}
