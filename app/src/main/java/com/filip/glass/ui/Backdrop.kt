package com.filip.glass.ui

import android.graphics.Bitmap
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.filip.glass.Effects
import com.filip.glass.Weather
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalTime
import java.util.Collections
import java.util.WeakHashMap
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

val LocalBackdrop = staticCompositionLocalOf<GraphicsLayer?> { null }

val LocalEffects = compositionLocalOf { Effects.Full }

private val shadersSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

private const val BLUR_SCALE = 4f

private val backdropBlur = BlurEffect(22f / BLUR_SCALE, 22f / BLUR_SCALE, TileMode.Clamp)

@Composable
fun BackdropSource(layer: GraphicsLayer, blurred: GraphicsLayer, content: @Composable () -> Unit) {
    val liquid = shadersSupported && LocalEffects.current == Effects.Full
    Box(
        Modifier.fillMaxSize().drawWithContent {
            layer.record { this@drawWithContent.drawContent() }
            drawLayer(layer)
            if (liquid) {
                val reduced = IntSize(ceil(size.width / BLUR_SCALE).toInt(), ceil(size.height / BLUR_SCALE).toInt())
                blurred.renderEffect = backdropBlur
                blurred.record(reduced) {
                    scale(1f / BLUR_SCALE, 1f / BLUR_SCALE, Offset.Zero) { drawLayer(layer) }
                }
            }
        },
    ) {
        content()
    }
}

@Composable
fun Modifier.liquidBackdrop(radius: Dp): Modifier {
    val source = LocalBackdrop.current
    if (source == null || !shadersSupported || LocalEffects.current != Effects.Full) return this
    return liquid(source, radius)
}

private class PanelGeometry {
    var size = IntSize.Zero
    var radius = -1f
}

private var refractionShader: RuntimeShader? = null

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun refraction(): RuntimeShader =
    refractionShader ?: RuntimeShader(REFRACTION_SHADER).also { refractionShader = it }

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun Modifier.liquid(source: GraphicsLayer, radius: Dp): Modifier {
    val panel = rememberGraphicsLayer()
    val geometry = remember { PanelGeometry() }
    var origin by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { origin = it.positionInRoot() }
        .drawBehind {
            val current = IntSize(size.width.toInt(), size.height.toInt())
            if (current.width <= 0 || current.height <= 0) return@drawBehind
            val radiusPx = min(radius.toPx(), size.minDimension / 2f)
            if (current != geometry.size || radiusPx != geometry.radius) {
                geometry.size = current
                geometry.radius = radiusPx
                val shader = refraction()
                shader.setFloatUniform("size", size.width, size.height)
                shader.setFloatUniform("radius", radiusPx)
                shader.setFloatUniform("depth", max(6f, min(size.minDimension * 0.32f, 26.dp.toPx())))
                panel.renderEffect = RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
            }
            val offset = origin
            panel.record(current) {
                translate(-offset.x, -offset.y) {
                    scale(BLUR_SCALE, BLUR_SCALE, Offset.Zero) { drawLayer(source) }
                }
            }
            drawLayer(panel)
        }
}

fun weatherKind(code: Int): Float = when (code) {
    0, 1 -> 0f
    2, 3 -> 1f
    in 51..67, in 80..82 -> 2f
    in 71..77, 85, 86 -> 3f
    45, 48 -> 4f
    in 95..99 -> 5f
    else -> 1f
}

private fun smooth(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private data class Light(val daylight: Float, val golden: Float)

private fun lightAt(minutes: Float, sunrise: Int, sunset: Int): Light {
    val day = smooth(sunrise - 40f, sunrise + 40f, minutes) * (1f - smooth(sunset - 40f, sunset + 40f, minutes))
    val golden = max(
        1f - (abs(minutes - sunrise) / 70f).coerceIn(0f, 1f),
        1f - (abs(minutes - sunset) / 70f).coerceIn(0f, 1f),
    )
    return Light(day, golden)
}

@Composable
fun Atmosphere(theme: Theme, weather: Weather?, accent: Color?, animate: Boolean) {
    if (!shadersSupported || LocalEffects.current == Effects.Off) return
    AtmosphereLayer(theme, weather, accent, animate)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun AtmosphereLayer(theme: Theme, weather: Weather?, accent: Color?, animate: Boolean) {
    val shader = remember { RuntimeShader(ATMOSPHERE_SHADER) }
    var time by remember { mutableFloatStateOf(0f) }
    val lead by animateColorAsState(accent ?: theme.tones[0], tween(900), label = "accent")
    val minutes by produceState(LocalTime.now().toSecondOfDay() / 60f) {
        while (true) {
            value = LocalTime.now().toSecondOfDay() / 60f
            kotlinx.coroutines.delay(60_000L)
        }
    }
    val light = lightAt(minutes, weather?.sunrise ?: 450, weather?.sunset ?: 990)
    val kind = weather?.let { weatherKind(it.code) } ?: 0f
    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        var last = 0L
        val start = System.currentTimeMillis() % TIME_WRAP_MS
        while (true) {
            withFrameMillis { frame ->
                if (frame - last >= 33L) {
                    last = frame
                    time = ((start + frame) % TIME_WRAP_MS) / 1000f
                }
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .size(maxWidth / 2, maxHeight / 2)
                .graphicsLayer {
                    scaleX = 2f
                    scaleY = 2f
                    transformOrigin = TransformOrigin(0f, 0f)
                    compositingStrategy = CompositingStrategy.Offscreen
                },
        ) {
            shader.setFloatUniform("resolution", size.width, size.height)
            shader.setFloatUniform("time", time)
            shader.setFloatUniform("weather", kind)
            shader.setFloatUniform("daylight", light.daylight)
            shader.setFloatUniform("golden", light.golden)
            shader.setFloatUniform("accentMix", if (accent != null) 0.85f else 0f)
            shader.setColorUniform("toneA", theme.tones[0].toArgb())
            shader.setColorUniform("toneB", theme.tones[1].toArgb())
            shader.setColorUniform("toneC", theme.tones[2].toArgb())
            shader.setColorUniform("accent", lead.toArgb())
            drawRect(ShaderBrush(shader))
        }
    }
}

private const val TIME_WRAP_MS = 10_000_000L

object ContentColor {
    private val cache = Collections.synchronizedMap(WeakHashMap<ImageBitmap, Color>())

    fun of(image: ImageBitmap): Color? {
        cache[image]?.let { return it }
        val source = image.asAndroidBitmap()
        val bitmap = if (source.config == Bitmap.Config.HARDWARE) {
            source.copy(Bitmap.Config.ARGB_8888, false) ?: return null
        } else {
            source
        }
        val small = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        if (bitmap !== source && bitmap !== small) bitmap.recycle()
        var best = 0f
        var red = 0f
        var green = 0f
        var blue = 0f
        var weight = 0f
        val hsv = FloatArray(3)
        for (y in 0 until small.height) {
            for (x in 0 until small.width) {
                val pixel = small.getPixel(x, y)
                android.graphics.Color.colorToHSV(pixel, hsv)
                val score = hsv[1] * hsv[2] * (1f - abs(hsv[2] - 0.65f))
                if (score < 0.12f) continue
                best = max(best, score)
                red += android.graphics.Color.red(pixel) * score
                green += android.graphics.Color.green(pixel) * score
                blue += android.graphics.Color.blue(pixel) * score
                weight += score
            }
        }
        if (small !== source) small.recycle()
        if (weight <= 0f || best < 0.2f) return null
        val color = Color(red / weight / 255f, green / weight / 255f, blue / weight / 255f)
        cache[image] = color
        return color
    }
}

@Composable
fun rememberContentColor(image: ImageBitmap?): Color? {
    val color by produceState<Color?>(null, image) {
        value = image?.let { withContext(Dispatchers.Default) { ContentColor.of(it) } }
    }
    return color
}
