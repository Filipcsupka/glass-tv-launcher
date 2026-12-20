package com.filip.glass.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.filip.glass.Tile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object RemoteImages {
    private const val MAX_FILES = 80
    private const val LOCK_STRIPES = 32
    private val memory = object : LruCache<String, ImageBitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.asAndroidBitmap().byteCount
    }
    private val locks = Array(LOCK_STRIPES) { Any() }

    fun cached(url: String): ImageBitmap? = memory.get(url)

    fun load(context: Context, url: String, maxWidth: Int): ImageBitmap? {
        memory.get(url)?.let { return it }
        synchronized(locks[Math.floorMod(url.hashCode(), LOCK_STRIPES)]) {
            memory.get(url)?.let { return it }
            val directory = File(context.cacheDir, "images").apply { mkdirs() }
            val file = File(directory, digest(url))
            val bytes = if (file.exists()) {
                file.setLastModified(System.currentTimeMillis())
                file.readBytes()
            } else {
                download(url)?.also {
                    save(file, it)
                    prune(directory)
                }
            } ?: return null
            val bitmap = decode(bytes, maxWidth)
            if (bitmap == null) {
                file.delete()
                return null
            }
            return bitmap.asImageBitmap().also { memory.put(url, it) }
        }
    }

    private fun decode(bytes: ByteArray, maxWidth: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxWidth) sample *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }

    private fun save(file: File, bytes: ByteArray) {
        val temp = File(file.parentFile, file.name + ".tmp")
        temp.writeBytes(bytes)
        if (!temp.renameTo(file)) temp.delete()
    }

    private fun download(url: String): ByteArray? = runCatching {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 8000
        connection.readTimeout = 10000
        try {
            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                connection.inputStream.use { it.readBytes() }
            } else {
                null
            }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private fun prune(directory: File) {
        val files = directory.listFiles { file -> !file.name.endsWith(".tmp") } ?: return
        if (files.size <= MAX_FILES) return
        files.sortedBy { it.lastModified() }.take(files.size - MAX_FILES).forEach { it.delete() }
    }

    private fun digest(value: String): String =
        MessageDigest.getInstance("SHA-1").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }
}

@Composable
fun rememberRemoteImage(url: String?, maxWidth: Int): ImageBitmap? {
    val context = LocalContext.current
    val image by produceState(url?.let { RemoteImages.cached(it) }, url) {
        value = url?.let { RemoteImages.cached(it) }
        if (url != null && value == null) {
            value = withContext(Dispatchers.IO) { runCatching { RemoteImages.load(context, url, maxWidth) }.getOrNull() }
        }
    }
    return image
}

object IconCache {
    private val cache = LruCache<String, ImageBitmap>(96)

    fun get(key: String): ImageBitmap? = cache.get(key)

    fun load(context: Context, tile: Tile): ImageBitmap? {
        val component = tile.component ?: return null
        val packages = context.packageManager
        return runCatching {
            val drawable = packages.getActivityInfo(component, 0).loadIcon(packages)
            val bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
            drawable.setBounds(0, 0, 96, 96)
            drawable.draw(Canvas(bitmap))
            bitmap.asImageBitmap()
        }.getOrNull()?.also { cache.put(tile.key, it) }
    }
}

@Composable
fun rememberIcon(tile: Tile): ImageBitmap? {
    val context = LocalContext.current
    val icon by produceState(IconCache.get(tile.key), tile.key) {
        if (value == null) value = withContext(Dispatchers.IO) { IconCache.load(context, tile) }
    }
    return icon
}

object LocalImages {
    private class Entry(val modified: Long, val image: ImageBitmap)

    private val memory = LruCache<String, Entry>(24)

    fun cached(path: String): ImageBitmap? = memory.get(path)?.image

    fun load(path: String): ImageBitmap? {
        val modified = File(path).lastModified()
        if (modified == 0L) return null
        memory.get(path)?.takeIf { it.modified == modified }?.let { return it.image }
        val bitmap = BitmapFactory.decodeFile(path) ?: return null
        return bitmap.asImageBitmap().also { memory.put(path, Entry(modified, it)) }
    }
}

@Composable
fun rememberLocalImage(path: String?, stamp: Long): ImageBitmap? {
    val image by produceState(path?.let { LocalImages.cached(it) }, path, stamp) {
        if (path == null) {
            value = null
            return@produceState
        }
        val loaded = withContext(Dispatchers.IO) { runCatching { LocalImages.load(path) }.getOrNull() }
        if (loaded != null || value == null) value = loaded
    }
    return image
}
