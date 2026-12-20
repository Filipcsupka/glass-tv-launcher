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
    private val memory = LruCache<String, ImageBitmap>(32)

    fun cached(url: String): ImageBitmap? = memory.get(url)

    fun load(context: Context, url: String, maxWidth: Int): ImageBitmap? {
        memory.get(url)?.let { return it }
        val directory = File(context.cacheDir, "images").apply { mkdirs() }
        val file = File(directory, digest(url))
        val bytes = if (file.exists()) {
            file.setLastModified(System.currentTimeMillis())
            file.readBytes()
        } else {
            download(url)?.also {
                file.writeBytes(it)
                prune(directory)
            }
        } ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= maxWidth) sample *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
        return bitmap.asImageBitmap().also { memory.put(url, it) }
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
        val files = directory.listFiles() ?: return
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
        if (url != null && value == null) {
            value = withContext(Dispatchers.IO) { RemoteImages.load(context, url, maxWidth) }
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
    private val memory = LruCache<String, ImageBitmap>(24)

    fun cached(path: String, stamp: Long): ImageBitmap? = memory.get("$path@$stamp")

    fun load(path: String, stamp: Long): ImageBitmap? {
        val key = "$path@$stamp"
        memory.get(key)?.let { return it }
        val bitmap = runCatching { BitmapFactory.decodeFile(path) }.getOrNull() ?: return null
        return bitmap.asImageBitmap().also { memory.put(key, it) }
    }
}

@Composable
fun rememberLocalImage(path: String?, stamp: Long): ImageBitmap? {
    val image by produceState(path?.let { LocalImages.cached(it, stamp) }, path, stamp) {
        if (path != null && value == null) {
            value = withContext(Dispatchers.IO) { LocalImages.load(path, stamp) }
        }
    }
    return image
}
