package com.filip.glass

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.Executors

data class Watched(
    val key: String,
    val packageName: String,
    val app: String,
    val title: String,
    val subtitle: String,
    val position: Long,
    val duration: Long,
    val updated: Long,
    val art: String?,
) {
    val progress: Float get() = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val remaining: Long get() = (duration - position).coerceAtLeast(0)
}

object WatchHistory {
    private const val LIMIT = 12
    private const val MIN_DURATION = 8 * 60 * 1000L
    private val audioApps = setOf(
        "com.spotify.tv.android",
        "com.google.android.youtube.tvmusic",
    )
    private val io = Executors.newSingleThreadExecutor()
    private var loaded = false

    var items by mutableStateOf<List<Watched>>(emptyList())
        private set

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val file = store(context)
        items = if (file.exists()) decode(file.readText()) else emptyList()
    }

    fun record(context: Context, controller: MediaController) {
        load(context)
        val packageName = controller.packageName
        if (packageName in audioApps || packageName == context.packageName) return
        val metadata = controller.metadata ?: return
        val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: return
        if (title.isBlank()) return
        val duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION)
        if (duration in 1 until MIN_DURATION) return
        val state = controller.playbackState ?: return
        val position = currentPosition(state)
        if (position < 30_000L) return
        val subtitle = listOfNotNull(
            metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE),
            metadata.getString(MediaMetadata.METADATA_KEY_ARTIST),
            metadata.getString(MediaMetadata.METADATA_KEY_ALBUM),
        ).firstOrNull { it.isNotBlank() && it != title }.orEmpty()
        val key = "$packageName|$title"
        val bitmap = metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val artFile = File(File(context.filesDir, "art"), digest(key) + ".jpg")
        val existing = items.firstOrNull { it.key == key }
        val entry = Watched(
            key = key,
            packageName = packageName,
            app = appLabel(context, packageName),
            title = title,
            subtitle = subtitle,
            position = position,
            duration = duration,
            updated = System.currentTimeMillis(),
            art = if (bitmap != null || existing?.art != null) artFile.absolutePath else null,
        )
        val finished = duration > 0 && position >= duration * 0.95
        val next = (if (finished) emptyList() else listOf(entry)) +
            items.filter { it.key != key }
        items = next.take(LIMIT)
        val snapshot = items
        val file = store(context)
        io.execute {
            if (bitmap != null && !finished) saveArt(bitmap, artFile)
            if (finished) artFile.delete()
            file.writeText(encode(snapshot))
        }
    }

    fun forget(context: Context, key: String) {
        items = items.filter { it.key != key }
        val snapshot = items
        io.execute { store(context).writeText(encode(snapshot)) }
    }

    private fun currentPosition(state: PlaybackState): Long {
        val base = state.position
        if (state.state != PlaybackState.STATE_PLAYING || state.lastPositionUpdateTime <= 0) return base
        val elapsed = SystemClock.elapsedRealtime() - state.lastPositionUpdateTime
        return base + (elapsed * state.playbackSpeed).toLong()
    }

    private fun saveArt(bitmap: Bitmap, file: File) {
        runCatching {
            file.parentFile?.mkdirs()
            val scale = (480f / bitmap.width).coerceAtMost(1f)
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
            } else {
                bitmap
            }
            file.outputStream().use { scaled.compress(Bitmap.CompressFormat.JPEG, 82, it) }
        }
    }

    private fun store(context: Context) = File(context.filesDir, "watch.json")

    private fun appLabel(context: Context, packageName: String): String = runCatching {
        val packages = context.packageManager
        packages.getApplicationLabel(packages.getApplicationInfo(packageName, 0)).toString()
    }.getOrDefault(packageName)

    private fun digest(value: String): String =
        MessageDigest.getInstance("SHA-1").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }

    private fun encode(items: List<Watched>): String = JSONArray(
        items.map {
            JSONObject()
                .put("key", it.key)
                .put("package", it.packageName)
                .put("app", it.app)
                .put("title", it.title)
                .put("subtitle", it.subtitle)
                .put("position", it.position)
                .put("duration", it.duration)
                .put("updated", it.updated)
                .put("art", it.art ?: "")
        },
    ).toString()

    private fun decode(json: String): List<Watched> = runCatching {
        val array = JSONArray(json)
        (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            Watched(
                key = item.getString("key"),
                packageName = item.getString("package"),
                app = item.optString("app"),
                title = item.getString("title"),
                subtitle = item.optString("subtitle"),
                position = item.optLong("position"),
                duration = item.optLong("duration"),
                updated = item.optLong("updated"),
                art = item.optString("art").takeIf { it.isNotBlank() },
            )
        }
    }.getOrDefault(emptyList())
}
