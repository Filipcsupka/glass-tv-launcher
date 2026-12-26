package io.github.glasstv

import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService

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
