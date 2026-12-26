package io.github.glasstv

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.AtomicFile
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CompletableDeferred
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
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
    val link: String? = null,
) {
    val progress: Float get() = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val remaining: Long get() = (duration - position).coerceAtLeast(0)
    val localArt: Boolean get() = art?.startsWith("/") == true
}

object WatchHistory {
    private const val LIMIT = 12
    private const val ART_WIDTH = 1280f
    private const val MIN_DURATION = 8 * 60 * 1000L
    private val audioApps = setOf(
        "com.spotify.tv.android",
        "com.google.android.youtube.tvmusic",
    )
    private val io = Executors.newSingleThreadExecutor()
    private val lookup = Executors.newSingleThreadExecutor()
    private val attempted = HashSet<String>()
    private val main = Handler(Looper.getMainLooper())
    private val loadedSignal = CompletableDeferred<Unit>()
    private val waiting = ArrayList<() -> Unit>()
    private var loading = false
    private var ready = false
    private val labels = HashMap<String, String>()
    private val artPrints = HashMap<String, Int>()

    var items by mutableStateOf<List<Watched>>(emptyList())
        private set

    val shown: List<Watched>
        get() {
            val published = WatchNext.items
            val publishers = published.mapTo(HashSet()) { it.packageName }
            return (published + items.filter { it.packageName !in publishers })
                .sortedByDescending { it.updated }
                .take(LIMIT)
        }

    fun load(context: Context) {
        if (loading) return
        loading = true
        val file = store(context)
        io.execute {
            val decoded = try {
                decode(String(AtomicFile(file).readFully()))
            } catch (_: IOException) {
                emptyList()
            }
            main.post {
                items = decoded
                ready = true
                loadedSignal.complete(Unit)
                resolveLinks(context)
                val queued = waiting.toList()
                waiting.clear()
                queued.forEach { it() }
            }
        }
    }

    suspend fun awaitLoaded(context: Context) {
        load(context)
        loadedSignal.await()
    }

    fun record(context: Context, controller: MediaController) {
        if (!ready) {
            load(context)
            waiting += { record(context, controller) }
            return
        }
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
        val artDir = File(context.filesDir, "art")
        val artFile = File(artDir, digest(key) + ".jpg")
        val existing = items.firstOrNull { it.key == key }
        if (existing == null) attempted.remove(key)
        val entry = Watched(
            key = key,
            packageName = packageName,
            app = labels.getOrPut(packageName) { appLabel(context, packageName) },
            title = title,
            subtitle = subtitle,
            position = position,
            duration = duration,
            updated = System.currentTimeMillis(),
            art = if (bitmap != null || existing?.art != null) artFile.absolutePath else null,
            link = existing?.link,
        )
        val finished = duration > 0 && position >= duration * 0.95
        val next = (if (finished) emptyList() else listOf(entry)) +
            items.filter { it.key != key }
        items = next.take(LIMIT)
        resolveLinks(context)
        val snapshot = items
        val file = store(context)
        io.execute {
            try {
                if (finished) {
                    artFile.delete()
                    artPrints.remove(key)
                } else if (bitmap != null) {
                    val print = fingerprint(bitmap)
                    if (!artFile.exists() || artPrints[key] != print) {
                        saveArt(bitmap, artFile)
                        artPrints[key] = print
                    }
                }
            } catch (_: Exception) {
            }
            try {
                write(file, snapshot)
                pruneArt(artDir, snapshot)
            } catch (_: Exception) {
            }
        }
    }

    fun forget(context: Context, key: String) {
        items = items.filter { it.key != key }
        val snapshot = items
        val file = store(context)
        val artDir = File(context.filesDir, "art")
        io.execute {
            try {
                write(file, snapshot)
                pruneArt(artDir, snapshot)
            } catch (_: Exception) {
            }
        }
    }

    private fun resolveLinks(context: Context) {
        items.filter { it.packageName == YouTubeLookup.PACKAGE && it.link == null && attempted.add(it.key) }
            .forEach { item ->
                lookup.execute {
                    val link = YouTubeLookup.link(item.title, item.subtitle) ?: return@execute
                    main.post { storeLink(context, item.key, link) }
                }
            }
    }

    private fun storeLink(context: Context, key: String, link: String) {
        if (items.none { it.key == key && it.link == null }) return
        items = items.map { if (it.key == key) it.copy(link = link) else it }
        val snapshot = items
        val file = store(context)
        io.execute {
            try {
                write(file, snapshot)
            } catch (_: Exception) {
            }
        }
    }

    private fun write(file: File, snapshot: List<Watched>) {
        val atomic = AtomicFile(file)
        val stream = atomic.startWrite()
        try {
            stream.write(encode(snapshot).toByteArray())
            atomic.finishWrite(stream)
        } catch (e: IOException) {
            atomic.failWrite(stream)
            throw e
        }
    }

    private fun pruneArt(directory: File, snapshot: List<Watched>) {
        val referenced = snapshot.mapNotNullTo(HashSet()) { it.art?.let(::File)?.name }
        directory.listFiles()?.forEach { if (it.name !in referenced) it.delete() }
    }

    private fun fingerprint(bitmap: Bitmap): Int {
        val sample = Bitmap.createScaledBitmap(bitmap, 8, 8, true)
        val pixels = IntArray(64)
        sample.getPixels(pixels, 0, 8, 0, 0, 8, 8)
        if (sample !== bitmap) sample.recycle()
        return 31 * (31 * bitmap.width + bitmap.height) + pixels.contentHashCode()
    }

    private fun currentPosition(state: PlaybackState): Long {
        val base = state.position
        if (state.state != PlaybackState.STATE_PLAYING || state.lastPositionUpdateTime <= 0) return base
        val elapsed = SystemClock.elapsedRealtime() - state.lastPositionUpdateTime
        return base + (elapsed * state.playbackSpeed).toLong()
    }

    private fun saveArt(bitmap: Bitmap, file: File) {
        val directory = file.parentFile ?: return
        directory.mkdirs()
        val scale = (ART_WIDTH / bitmap.width).coerceAtMost(1f)
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
        } else {
            bitmap
        }
        val temp = File(directory, file.name + ".tmp")
        try {
            temp.outputStream().use { scaled.compress(Bitmap.CompressFormat.JPEG, 82, it) }
        } finally {
            if (scaled !== bitmap) scaled.recycle()
        }
        if (!temp.renameTo(file)) temp.delete()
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
                .put("link", it.link ?: "")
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
                link = item.optString("link").takeIf { it.isNotBlank() },
            )
        }
    }.getOrDefault(emptyList())
}
