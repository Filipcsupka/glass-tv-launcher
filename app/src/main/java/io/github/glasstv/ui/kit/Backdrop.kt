package io.github.glasstv.ui.kit

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.glasstv.Tile
import io.github.glasstv.ui.theme.LocalTheme
import io.github.glasstv.ui.theme.SurfaceStyle
import io.github.glasstv.ui.theme.Theme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.util.Random

sealed interface ArtSource {
    val key: String
}

data class RemoteArt(val url: String) : ArtSource {
    override val key: String get() = url
}

data class LocalArt(val path: String, val stamp: Long) : ArtSource {
    override val key: String get() = "$path@$stamp"
}

data class BrandArt(val tile: Tile) : ArtSource {
    override val key: String get() = "brand:${tile.key}"
}

data object AmbientArt : ArtSource {
    override val key: String get() = "ambient"
}

class Baked(val image: ImageBitmap, val frost: ImageBitmap?, val left: Float, val bottom: Float) {
    val whole: Boolean get() = left == 0f && bottom == 1f
    val bytes: Int get() = image.width * image.height * 4 + (frost?.let { it.width * it.height * 4 } ?: 0)
}

@Stable
class BackdropState {
    var frost by mutableStateOf<ImageBitmap?>(null)
        internal set
}

val LocalBackdrop = staticCompositionLocalOf { BackdropState() }

object HeroArt {
    private const val MAX_WIDTH = 1920
    private const val FROST_WIDTH = 480
    private const val FROST_HEIGHT = 270
    private const val GRAIN = 128
    private const val BANNER_MIN_WIDTH = 320
    private const val BANNER_STRETCH = 1.25f
    private const val ART_LEFT = 0.25f
    private const val FADE_RIGHT = 0.74f
    private const val ART_BOTTOM = 0.78f
    private const val CACHE_BYTES = 44 * 1024 * 1024
    private val cache = object : LruCache<String, Baked>(CACHE_BYTES) {
        override fun sizeOf(key: String, value: Baked): Int = value.bytes
    }
    private val smooth = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    private val grain: Bitmap by lazy {
        val random = Random(7)
        val pixels = IntArray(GRAIN * GRAIN) { (random.nextInt(8) shl 24) or 0x00FFFFFF }
        Bitmap.createBitmap(pixels, GRAIN, GRAIN, Bitmap.Config.ARGB_8888)
    }

    private class Frame(val width: Int, val height: Int)

    fun cached(source: ArtSource, theme: Theme): Baked? = cache.get(theme.id + source.key)

    fun trim() = cache.evictAll()

    suspend fun load(context: Context, source: ArtSource, theme: Theme): Baked? {
        cached(source, theme)?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                bake(context, source, theme)?.also { cache.put(theme.id + source.key, it) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                null
            }
        }
    }

    private suspend fun bake(context: Context, source: ArtSource, theme: Theme): Baked? {
        val metrics = context.resources.displayMetrics
        val width = metrics.widthPixels.coerceAtMost(MAX_WIDTH)
        val frame = Frame(width, width * metrics.heightPixels / metrics.widthPixels)
        val background = theme.colors.background.toArgb()
        val glass = theme.surface == SurfaceStyle.Glass
        val art = when (source) {
            is RemoteArt -> RemoteImages.decode(context, source.url, (frame.width * (1f - ART_LEFT)).toInt()) ?: return null
            is LocalArt -> LocalImages.decode(source.path, (frame.width * (1f - ART_LEFT)).toInt()) ?: return null
            else -> null
        }
        val left = if (art != null) ART_LEFT else 0f
        val bottom = if (art != null) ART_BOTTOM else 1f
        var scratch: Bitmap? = null
        try {
            currentCoroutineContext().ensureActive()
            val bitmap = Bitmap.createBitmap(
                (frame.width * (1f - left)).toInt(),
                (frame.height * bottom).toInt(),
                Bitmap.Config.ARGB_8888,
            )
            scratch = bitmap
            val canvas = Canvas(bitmap)
            canvas.drawColor(background)
            when {
                art != null -> photo(canvas, art, bitmap.width.toFloat(), bitmap.height.toFloat(), background)
                source is BrandArt && source.tile.isPlayStation -> console(canvas, frame, theme)
                source is BrandArt -> brand(context, canvas, frame, source, theme)
                glass -> aurora(canvas, frame)
                else -> grid(canvas, frame, theme)
            }
            currentCoroutineContext().ensureActive()
            val frost = if (glass) frost(bitmap, background, left, bottom) else null
            currentCoroutineContext().ensureActive()
            val image = bitmap.uploaded()
            if (image === bitmap) scratch = null
            return Baked(image.asImageBitmap(), frost?.released()?.asImageBitmap(), left, bottom)
        } finally {
            art?.recycle()
            scratch?.recycle()
        }
    }

    private fun Bitmap.released(): Bitmap {
        val hardware = uploaded()
        if (hardware !== this) recycle()
        return hardware
    }

    private fun photo(canvas: Canvas, art: Bitmap, width: Float, height: Float, background: Int) {
        val ratio = width / height
        val crop = if (art.width.toFloat() / art.height > ratio) {
            val span = (art.height * ratio).toInt()
            val start = (art.width - span) / 2
            Rect(start, 0, start + span, art.height)
        } else {
            val span = (art.width / ratio).toInt()
            val start = ((art.height - span) * 0.25f).toInt()
            Rect(0, start, art.width, start + span)
        }
        canvas.drawBitmap(art, crop, RectF(0f, 0f, width, height), smooth)
        val fadeEnd = width * (FADE_RIGHT - ART_LEFT) / (1f - ART_LEFT)
        val lower = height * 0.34f / ART_BOTTOM
        val upper = height * 0.2f / ART_BOTTOM
        fade(canvas, background, 0f, 0f, fadeEnd, 0f, 1f, 0f, RectF(0f, 0f, fadeEnd, height), late = true)
        fade(canvas, background, 0f, lower, 0f, height, 0f, 1f, RectF(0f, lower, width, height))
        fade(canvas, background, 0f, 0f, 0f, upper, 0.55f, 0f, RectF(0f, 0f, width, upper))
    }

    private fun fade(
        canvas: Canvas,
        color: Int,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        from: Float,
        to: Float,
        area: RectF,
        late: Boolean = false,
    ) {
        val steps = 9
        val colors = IntArray(steps)
        val stops = FloatArray(steps)
        for (index in 0 until steps) {
            val t = index / (steps - 1f)
            val eased = if (late) t * t else t * t * (3f - 2f * t)
            val alpha = from + (to - from) * eased
            colors[index] = (color and 0x00FFFFFF) or ((alpha * 255).toInt().coerceIn(0, 255) shl 24)
            stops[index] = t
        }
        val paint = Paint().apply {
            isDither = true
            shader = LinearGradient(startX, startY, endX, endY, colors, stops, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(area, paint)
    }

    private fun glow(canvas: Canvas, frame: Frame, x: Float, y: Float, radius: Float, color: Int, strength: Float) {
        val inner = (color and 0x00FFFFFF) or ((strength * 255).toInt() shl 24)
        val middle = (color and 0x00FFFFFF) or ((strength * 0.4f * 255).toInt() shl 24)
        val paint = Paint().apply {
            isDither = true
            shader = RadialGradient(
                x,
                y,
                radius,
                intArrayOf(inner, middle, color and 0x00FFFFFF),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, frame.width.toFloat(), frame.height.toFloat(), paint)
    }

    private fun grained(canvas: Canvas, frame: Frame) {
        val paint = Paint().apply { shader = BitmapShader(grain, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT) }
        canvas.drawRect(0f, 0f, frame.width.toFloat(), frame.height.toFloat(), paint)
    }

    private fun settle(canvas: Canvas, frame: Frame, background: Int) {
        val width = frame.width.toFloat()
        val height = frame.height.toFloat()
        fade(canvas, background, 0f, height * 0.46f, 0f, height * ART_BOTTOM, 0f, 1f, RectF(0f, height * 0.46f, width, height))
    }

    private fun stage(canvas: Canvas, frame: Frame, theme: Theme, tint: Int) {
        val width = frame.width.toFloat()
        val height = frame.height.toFloat()
        if (theme.surface == SurfaceStyle.Flat) {
            grid(canvas, frame, theme)
        } else {
            glow(canvas, frame, width * 0.72f, height * 0.34f, width * 0.52f, tint, 0.62f)
            glow(canvas, frame, width * 0.98f, height * 0.05f, width * 0.36f, AppArts.mix(tint, Color.WHITE, 0.35f), 0.3f)
            grained(canvas, frame)
        }
    }

    private fun console(canvas: Canvas, frame: Frame, theme: Theme) {
        val flat = theme.surface == SurfaceStyle.Flat
        stage(canvas, frame, theme, PlayStationArt.BLUE)
        PlayStationArt.hero(
            frame.width.toFloat(),
            frame.height.toFloat(),
            flat,
            theme.colors.text.toArgb(),
            theme.colors.outline.toArgb(),
        ).draw(canvas)
        if (!flat) settle(canvas, frame, theme.colors.background.toArgb())
    }

    private fun brand(context: Context, canvas: Canvas, frame: Frame, source: BrandArt, theme: Theme) {
        val flat = theme.surface == SurfaceStyle.Flat
        val background = theme.colors.background.toArgb()
        val cardWidth = frame.width * 0.3f
        val cardHeight = cardWidth * 9f / 16f
        val banner = AppArts.mark(context, source.tile, banner = true)?.takeIf { it.nativeWidth >= BANNER_MIN_WIDTH }
        val icon = if (banner == null) {
            AppArts.mark(context, source.tile, banner = false)
                ?: AppArts.icon(context, source.tile)?.let { Mark(it, it.intrinsicWidth.takeIf { size -> size > 0 } ?: Int.MAX_VALUE) }
        } else {
            null
        }
        val reach = banner?.let { it.nativeWidth.toFloat() * BANNER_STRETCH } ?: cardWidth
        val width = if (reach >= cardWidth) cardWidth else reach.coerceAtMost(cardWidth * 0.84f)
        val height = width * cardHeight / cardWidth
        val framed = banner != null && width < cardWidth
        val art = banner?.let { mark ->
            Bitmap.createBitmap(width.toInt(), height.toInt(), Bitmap.Config.ARGB_8888).also { target ->
                mark.drawable.setBounds(0, 0, target.width, target.height)
                mark.drawable.draw(Canvas(target))
            }
        }
        val extent = icon?.let { (cardHeight * 0.5f).coerceAtMost(it.nativeWidth.toFloat()).toInt() } ?: 0
        val emblem = icon?.let { mark ->
            Bitmap.createBitmap(extent, extent, Bitmap.Config.ARGB_8888).also { target ->
                mark.drawable.setBounds(0, 0, extent, extent)
                mark.drawable.draw(Canvas(target))
            }
        }
        val tint = (art ?: emblem)?.let { AppArts.dominant(it) } ?: theme.colors.accent.toArgb()
        stage(canvas, frame, theme, tint)
        if (art == null && emblem == null) {
            if (!flat) settle(canvas, frame, background)
            return
        }
        val centerX = frame.width * 0.72f
        val centerY = frame.height * 0.34f
        val card = RectF(
            centerX - cardWidth / 2f,
            centerY - cardHeight / 2f,
            centerX + cardWidth / 2f,
            centerY + cardHeight / 2f,
        )
        val radius = if (flat) 0f else frame.width * 0.016f
        canvas.save()
        canvas.clipPath(Path().apply { addRoundRect(card, radius, radius, Path.Direction.CW) })
        if (art == null || framed) {
            if (flat) {
                canvas.drawColor(theme.colors.surface.toArgb())
            } else {
                val fill = Paint().apply {
                    isDither = true
                    shader = LinearGradient(
                        card.left,
                        card.top,
                        card.right,
                        card.bottom,
                        AppArts.mix(tint, Color.WHITE, 0.12f),
                        AppArts.mix(tint, background, 0.62f),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(card, fill)
                val sheen = Paint().apply {
                    isDither = true
                    shader = RadialGradient(
                        card.left + cardWidth * 0.2f,
                        card.top,
                        cardWidth * 0.8f,
                        intArrayOf(0x38FFFFFF, 0x00FFFFFF),
                        null,
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(card, sheen)
            }
        }
        if (art != null) {
            val inner = RectF(centerX - width / 2f, centerY - height / 2f, centerX + width / 2f, centerY + height / 2f)
            if (framed) {
                val corner = radius * 0.6f
                canvas.clipPath(Path().apply { addRoundRect(inner, corner, corner, Path.Direction.CW) })
            }
            canvas.drawBitmap(art, inner.left, inner.top, smooth)
            art.recycle()
        } else if (emblem != null) {
            canvas.drawBitmap(emblem, centerX - extent / 2f, centerY - extent / 2f, smooth)
            emblem.recycle()
        }
        canvas.restore()
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = if (flat) 3f else 2f
            color = if (flat) theme.colors.outline.toArgb() else 0x40FFFFFF
        }
        canvas.drawRoundRect(card, radius, radius, stroke)
        if (!flat) settle(canvas, frame, background)
    }

    private fun aurora(canvas: Canvas, frame: Frame) {
        val width = frame.width.toFloat()
        val height = frame.height.toFloat()
        glow(canvas, frame, width * 0.80f, height * 0.18f, width * 0.55f, 0xFF3D2FD6.toInt(), 0.6f)
        glow(canvas, frame, width * 0.46f, -height * 0.05f, width * 0.42f, 0xFF0E9FB3.toInt(), 0.42f)
        glow(canvas, frame, width * 1.02f, height * 0.62f, width * 0.40f, 0xFFB5347F.toInt(), 0.36f)
        glow(canvas, frame, width * 0.10f, height * 0.95f, width * 0.45f, 0xFF16307A.toInt(), 0.35f)
        grained(canvas, frame)
    }

    private fun grid(canvas: Canvas, frame: Frame, theme: Theme) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = theme.colors.surface.toArgb() }
        val step = frame.width / 48
        val dot = frame.width / 1600f
        var y = step / 2
        while (y < frame.height) {
            var x = step / 2
            while (x < frame.width) {
                canvas.drawRect(x - dot, y - dot, x + dot, y + dot, paint)
                x += step
            }
            y += step
        }
    }

    private fun frost(source: Bitmap, background: Int, left: Float, bottom: Float): Bitmap {
        val wide = FROST_WIDTH * 3
        val tall = FROST_HEIGHT * 3
        val middle = Bitmap.createBitmap(wide, tall, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(middle)
        canvas.drawColor(background)
        canvas.drawBitmap(source, null, RectF(wide * left, 0f, wide.toFloat(), tall * bottom), smooth)
        val small = Bitmap.createScaledBitmap(middle, FROST_WIDTH, FROST_HEIGHT, true)
        middle.recycle()
        val pixels = IntArray(FROST_WIDTH * FROST_HEIGHT)
        small.getPixels(pixels, 0, FROST_WIDTH, 0, 0, FROST_WIDTH, FROST_HEIGHT)
        val scratch = IntArray(pixels.size)
        repeat(3) {
            blur(pixels, scratch, FROST_WIDTH, FROST_HEIGHT, 1, FROST_WIDTH)
            blur(scratch, pixels, FROST_HEIGHT, FROST_WIDTH, FROST_WIDTH, 1)
        }
        val hsv = FloatArray(3)
        for (index in pixels.indices) {
            Color.colorToHSV(pixels[index], hsv)
            hsv[1] = (hsv[1] * 1.2f).coerceAtMost(1f)
            hsv[2] = (hsv[2] * 0.92f + 0.04f).coerceAtMost(1f)
            pixels[index] = Color.HSVToColor(hsv)
        }
        small.setPixels(pixels, 0, FROST_WIDTH, 0, 0, FROST_WIDTH, FROST_HEIGHT)
        return small
    }

    private fun blur(from: IntArray, to: IntArray, length: Int, lines: Int, step: Int, lineStep: Int) {
        val radius = 2
        val window = radius * 2 + 1
        for (line in 0 until lines) {
            val base = line * lineStep
            var red = 0
            var green = 0
            var blue = 0
            for (offset in -radius..radius) {
                val pixel = from[base + offset.coerceIn(0, length - 1) * step]
                red += Color.red(pixel)
                green += Color.green(pixel)
                blue += Color.blue(pixel)
            }
            for (position in 0 until length) {
                to[base + position * step] = Color.rgb(red / window, green / window, blue / window)
                val leaving = from[base + (position - radius).coerceIn(0, length - 1) * step]
                val entering = from[base + (position + radius + 1).coerceIn(0, length - 1) * step]
                red += Color.red(entering) - Color.red(leaving)
                green += Color.green(entering) - Color.green(leaving)
                blue += Color.blue(entering) - Color.blue(leaving)
            }
        }
    }
}

private fun DrawScope.drawBaked(baked: Baked, alpha: Float) {
    val left = (size.width * baked.left).toInt()
    drawImage(
        baked.image,
        dstOffset = IntOffset(left, 0),
        dstSize = IntSize(size.width.toInt() - left, (size.height * baked.bottom).toInt()),
        alpha = alpha,
    )
}

@Composable
fun Backdrop(source: ArtSource, state: BackdropState, modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext
    val theme = LocalTheme.current
    var current by remember { mutableStateOf(HeroArt.cached(source, theme)) }
    var previous by remember { mutableStateOf<Baked?>(null) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(source.key, theme.id) {
        if (fade.value < 1f) {
            if (fade.value < 0.5f) current = previous ?: current
            previous = null
            fade.snapTo(1f)
        }
        state.frost = current?.frost
        val baked = HeroArt.load(context, source, theme) ?: HeroArt.load(context, AmbientArt, theme)
        if (baked === current) return@LaunchedEffect
        if (baked == null) {
            current = null
            state.frost = null
            return@LaunchedEffect
        }
        previous = current
        current = baked
        fade.snapTo(0f)
        fade.animateTo(0.5f, tween(140, easing = LinearEasing))
        state.frost = baked.frost
        fade.animateTo(1f, tween(140, easing = LinearEasing))
        previous = null
    }
    val base = theme.colors.background
    Canvas(modifier.fillMaxSize()) {
        val back = previous
        val front = current
        val amount = fade.value
        val settled = front != null && front.whole && amount >= 1f
        if (!settled && (back == null || !back.whole)) drawRect(base)
        if (back != null) drawBaked(back, 1f)
        if (front != null) {
            if (!front.whole && back != null) drawRect(base, alpha = amount)
            drawBaked(front, amount)
        }
    }
}
