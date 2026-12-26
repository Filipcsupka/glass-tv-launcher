package io.github.glasstv.ui.kit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.util.DisplayMetrics
import android.util.LruCache
import android.util.TypedValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import io.github.glasstv.Tile
import io.github.glasstv.ui.theme.LocalTheme
import io.github.glasstv.ui.theme.SurfaceStyle
import io.github.glasstv.ui.theme.Theme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

fun Bitmap.uploaded(): Bitmap = copy(Bitmap.Config.HARDWARE, false) ?: this

private fun sampleFor(width: Int, maxWidth: Int): Int {
    var sample = 1
    while (width / (sample * 2) >= maxWidth) sample *= 2
    return sample
}

object RemoteImages {
    private const val MAX_FILES = 80
    private const val LOCK_STRIPES = 32
    private val memory = object : LruCache<String, ImageBitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
    }
    private val locks = Array(LOCK_STRIPES) { Any() }

    fun cached(url: String): ImageBitmap? = memory.get(url)

    fun trim() = memory.evictAll()

    fun load(context: Context, url: String, maxWidth: Int): ImageBitmap? {
        memory.get(url)?.let { return it }
        val bitmap = decode(context, url, maxWidth) ?: return null
        return bitmap.uploaded().asImageBitmap().also { memory.put(url, it) }
    }

    fun decode(context: Context, url: String, maxWidth: Int): Bitmap? {
        synchronized(locks[Math.floorMod(url.hashCode(), LOCK_STRIPES)]) {
            val directory = File(context.cacheDir, "images").apply { mkdirs() }
            val file = File(directory, digest(url))
            val bytes = if (file.exists()) {
                file.setLastModified(System.currentTimeMillis())
                file.readBytes()
            } else {
                download(context, url)?.also {
                    save(file, it)
                    prune(directory)
                }
            } ?: return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val options = BitmapFactory.Options().apply { inSampleSize = sampleFor(bounds.outWidth, maxWidth) }
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            if (bitmap == null) file.delete()
            return bitmap
        }
    }

    private fun save(file: File, bytes: ByteArray) {
        val temp = File(file.parentFile, file.name + ".tmp")
        temp.writeBytes(bytes)
        if (!temp.renameTo(file)) temp.delete()
    }

    private fun download(context: Context, url: String): ByteArray? = runCatching {
        if (url.startsWith("content:") || url.startsWith("android.resource:")) {
            return@runCatching context.contentResolver.openInputStream(Uri.parse(url))?.use { it.readBytes() }
        }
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
    val context = LocalContext.current.applicationContext
    val image by produceState(url?.let { RemoteImages.cached(it) }, url) {
        value = url?.let { RemoteImages.cached(it) }
        if (url != null && value == null) {
            value = withContext(Dispatchers.IO) { runCatching { RemoteImages.load(context, url, maxWidth) }.getOrNull() }
        }
    }
    return image
}

object LocalImages {
    private class Entry(val modified: Long, val image: ImageBitmap)

    private val memory = LruCache<String, Entry>(24)

    fun cached(path: String): ImageBitmap? = memory.get(path)?.image

    fun trim() = memory.evictAll()

    fun load(path: String, maxWidth: Int): ImageBitmap? {
        val modified = File(path).lastModified()
        if (modified == 0L) return null
        memory.get(path)?.takeIf { it.modified == modified }?.let { return it.image }
        val bitmap = decode(path, maxWidth) ?: return null
        return bitmap.uploaded().asImageBitmap().also { memory.put(path, Entry(modified, it)) }
    }

    fun decode(path: String, maxWidth: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0) return null
        val options = BitmapFactory.Options().apply { inSampleSize = sampleFor(bounds.outWidth, maxWidth) }
        return BitmapFactory.decodeFile(path, options)
    }
}

@Composable
fun rememberLocalImage(path: String?, stamp: Long, maxWidth: Int): ImageBitmap? {
    val image by produceState(path?.let { LocalImages.cached(it) }, path, stamp) {
        if (path == null) {
            value = null
            return@produceState
        }
        val loaded = withContext(Dispatchers.IO) { runCatching { LocalImages.load(path, maxWidth) }.getOrNull() }
        if (loaded != null || value == null) value = loaded
    }
    return image
}

class AppArt(val image: ImageBitmap, val tint: Int, val plain: Boolean)

class Mark(val drawable: Drawable, val nativeWidth: Int)

object AppArts {
    private const val WIDTH = 384
    private const val HEIGHT = 216
    private const val ICON_SHARE = 0.48f
    private val cache = LruCache<String, AppArt>(96)

    fun banner(context: Context, tile: Tile): Drawable? {
        val component = tile.component ?: return null
        val packages = context.packageManager
        return runCatching { packages.getActivityInfo(component, 0).loadBanner(packages) }.getOrNull()
    }

    fun icon(context: Context, tile: Tile): Drawable? {
        val component = tile.component ?: return null
        val packages = context.packageManager
        return runCatching { packages.getActivityInfo(component, 0).loadIcon(packages) }.getOrNull()
    }

    fun mark(context: Context, tile: Tile, banner: Boolean): Mark? {
        val component = tile.component ?: return null
        val packages = context.packageManager
        return runCatching {
            val info = packages.getActivityInfo(component, 0)
            val id = if (banner) {
                info.bannerResource
            } else {
                info.iconResource
            }
            if (id == 0) return null
            val resources = packages.getResourcesForApplication(info.applicationInfo)
            val drawable = resources.getDrawableForDensity(id, DisplayMetrics.DENSITY_XXXHIGH, null) ?: return null
            val bitmap = (drawable as? BitmapDrawable)?.bitmap ?: return Mark(drawable, Int.MAX_VALUE)
            val value = TypedValue()
            resources.getValueForDensity(id, DisplayMetrics.DENSITY_XXXHIGH, value, true)
            val native = when (value.density) {
                TypedValue.DENSITY_NONE -> bitmap.width
                TypedValue.DENSITY_DEFAULT -> bitmap.width * DisplayMetrics.DENSITY_DEFAULT / bitmap.density
                else -> bitmap.width * value.density / bitmap.density
            }
            Mark(drawable, native)
        }.getOrNull()
    }

    fun cached(tile: Tile, theme: Theme): AppArt? = cache.get(theme.id + tile.key)

    fun trim() = cache.evictAll()

    fun load(context: Context, tile: Tile, theme: Theme): AppArt? {
        cached(tile, theme)?.let { return it }
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val banner = banner(context, tile)
        val tint: Int
        if (banner != null) {
            banner.setBounds(0, 0, WIDTH, HEIGHT)
            banner.draw(canvas)
            tint = dominant(bitmap)
        } else {
            val icon = mark(context, tile, banner = false)?.drawable ?: icon(context, tile) ?: return null
            val extent = (HEIGHT * ICON_SHARE).toInt()
            val emblem = Bitmap.createBitmap(extent, extent, Bitmap.Config.ARGB_8888)
            icon.setBounds(0, 0, extent, extent)
            icon.draw(Canvas(emblem))
            tint = dominant(emblem)
            val left = (WIDTH - extent) / 2f
            val top = HEIGHT * 0.41f - extent / 2f
            val base = theme.colors.background.toArgb()
            if (theme.surface == SurfaceStyle.Flat) {
                canvas.drawColor(theme.colors.surface.toArgb())
            } else {
                val fill = Paint().apply {
                    isDither = true
                    shader = LinearGradient(
                        0f,
                        0f,
                        WIDTH.toFloat(),
                        HEIGHT.toFloat(),
                        mix(tint, base, 0.18f),
                        mix(tint, base, 0.74f),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), fill)
                val sheen = Paint().apply {
                    isDither = true
                    shader = RadialGradient(
                        WIDTH * 0.2f,
                        0f,
                        WIDTH * 0.8f,
                        intArrayOf(0x33FFFFFF, 0x00FFFFFF),
                        null,
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), sheen)
                val offset = IntArray(2)
                val soft = Paint().apply { maskFilter = BlurMaskFilter(extent * 0.09f, BlurMaskFilter.Blur.NORMAL) }
                val shadow = emblem.extractAlpha(soft, offset)
                canvas.drawBitmap(shadow, left + offset[0], top + offset[1] + extent * 0.06f, Paint().apply { color = 0x73000000 })
                shadow.recycle()
            }
            canvas.drawBitmap(emblem, left, top, Paint(Paint.FILTER_BITMAP_FLAG))
            emblem.recycle()
        }
        val image = bitmap.uploaded()
        if (image !== bitmap) bitmap.recycle()
        val art = AppArt(image.asImageBitmap(), tint, plain = banner == null)
        cache.put(theme.id + tile.key, art)
        return art
    }

    fun dominant(bitmap: Bitmap): Int {
        val sample = Bitmap.createScaledBitmap(bitmap, 16, 16, true)
        val pixels = IntArray(256)
        sample.getPixels(pixels, 0, 16, 0, 0, 16, 16)
        if (sample !== bitmap) sample.recycle()
        val hsv = FloatArray(3)
        var weight = 0f
        var red = 0f
        var green = 0f
        var blue = 0f
        for (pixel in pixels) {
            if (Color.alpha(pixel) < 128) continue
            Color.colorToHSV(pixel, hsv)
            val share = hsv[1] * hsv[2] + 0.02f
            weight += share
            red += Color.red(pixel) * share
            green += Color.green(pixel) * share
            blue += Color.blue(pixel) * share
        }
        if (weight < 1f) return NEUTRAL
        return Color.rgb((red / weight).toInt(), (green / weight).toInt(), (blue / weight).toInt())
    }

    fun mix(from: Int, to: Int, amount: Float): Int = Color.rgb(
        (Color.red(from) + (Color.red(to) - Color.red(from)) * amount).toInt(),
        (Color.green(from) + (Color.green(to) - Color.green(from)) * amount).toInt(),
        (Color.blue(from) + (Color.blue(to) - Color.blue(from)) * amount).toInt(),
    )

    const val NEUTRAL = 0xFF5B6B8C.toInt()
}

@Composable
fun rememberAppArt(tile: Tile): AppArt? {
    val context = LocalContext.current.applicationContext
    val theme = LocalTheme.current
    val art by produceState(AppArts.cached(tile, theme), tile.key, theme.id) {
        value = AppArts.cached(tile, theme)
        if (value == null) value = withContext(Dispatchers.IO) { AppArts.load(context, tile, theme) }
    }
    return art
}
