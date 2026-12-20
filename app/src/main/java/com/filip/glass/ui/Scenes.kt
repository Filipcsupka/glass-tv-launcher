package com.filip.glass.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

fun DrawScope.drawScene(theme: Theme) {
    drawRect(theme.backdrop)
    when (theme.scene) {
        Scene.Aurora -> aurora(theme)
        Scene.Skyline -> skyline(theme)
        Scene.Pastel -> pastel(theme)
        Scene.RetroSun -> retroSun(theme)
        Scene.NorthernLights -> northernLights(theme)
        Scene.Forest -> forest(theme)
        Scene.Wave -> wave(theme)
        Scene.Moon -> moon(theme)
        Scene.Matte -> matte(theme)
    }
}

private fun DrawScope.glow(color: Color, x: Float, y: Float, radius: Float, alpha: Float) {
    val center = Offset(size.width * x, size.height * y)
    val r = size.width * radius
    drawCircle(
        brush = Brush.radialGradient(listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)), center, r),
        radius = r,
        center = center,
    )
}

private fun DrawScope.verticalSky(colors: List<Color>) {
    drawRect(Brush.verticalGradient(colors))
}

private fun DrawScope.stars(seed: Int, count: Int, color: Color, maxY: Float) {
    val random = Random(seed)
    repeat(count) {
        val radius = size.minDimension * (0.0008f + random.nextFloat() * 0.0016f)
        drawCircle(
            color.copy(alpha = 0.25f + random.nextFloat() * 0.55f),
            radius,
            Offset(random.nextFloat() * size.width, random.nextFloat() * size.height * maxY),
        )
    }
}

private fun DrawScope.ridge(
    seed: Int,
    base: Float,
    amplitude: Float,
    color: Color,
    peaks: Int,
    sharp: Boolean = true,
) {
    val random = Random(seed)
    val path = Path().apply {
        moveTo(0f, size.height)
        lineTo(0f, size.height * base)
        val step = size.width / peaks
        for (i in 0..peaks) {
            val x = i * step
            val y = size.height * (base - amplitude * (0.3f + random.nextFloat() * 0.7f))
            if (sharp) {
                lineTo(x + step / 2f, y)
                lineTo(x + step, size.height * (base - amplitude * random.nextFloat() * 0.3f))
            } else {
                quadraticTo(x + step / 2f, y, x + step, size.height * base)
            }
        }
        lineTo(size.width, size.height)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.aurora(theme: Theme) {
    val (a, b, c, d) = theme.tones
    glow(a, 0.12f, 0.05f, 0.55f, 0.85f)
    glow(b, 0.92f, 0.18f, 0.45f, 0.70f)
    glow(c, 0.62f, 1.05f, 0.50f, 0.55f)
    glow(d, 0.02f, 0.98f, 0.40f, 0.55f)
}

private fun DrawScope.skyline(theme: Theme) {
    val (purple, pink, cyan, amber) = theme.tones
    verticalSky(listOf(Color(0xFF0F1020), Color(0xFF1A1B26), Color(0xFF2B1F45), Color(0xFF3A1F4A)))
    stars(11, 140, theme.text, 0.55f)
    glow(pink, 0.5f, 0.92f, 0.65f, 0.35f)
    glow(purple, 0.15f, 0.75f, 0.35f, 0.35f)
    glow(cyan, 0.88f, 0.70f, 0.30f, 0.25f)
    val random = Random(7)
    val layers = listOf(Color(0xFF1C1B33) to 0.38f, Color(0xFF12121F) to 0.26f)
    layers.forEachIndexed { index, (color, maxHeight) ->
        var x = -size.width * 0.02f
        while (x < size.width) {
            val w = size.width * (0.025f + random.nextFloat() * 0.045f)
            val h = size.height * (0.06f + random.nextFloat() * maxHeight)
            val top = size.height - h
            drawRect(color, Offset(x, top), Size(w, h))
            if (index == 1) {
                val cols = (w / (size.width * 0.007f)).toInt().coerceAtLeast(1)
                val rows = (h / (size.height * 0.018f)).toInt()
                for (r in 1 until rows) {
                    for (cIndex in 0 until cols) {
                        if (random.nextFloat() < 0.16f) {
                            val tone = if (random.nextBoolean()) amber else cyan
                            drawRect(
                                tone.copy(alpha = 0.35f + random.nextFloat() * 0.4f),
                                Offset(x + w * (cIndex + 0.3f) / cols, top + r * size.height * 0.018f),
                                Size(size.width * 0.0025f, size.height * 0.006f),
                            )
                        }
                    }
                }
            }
            x += w + size.width * (if (index == 0) 0.004f else 0.008f)
        }
    }
}

private fun DrawScope.pastel(theme: Theme) {
    val (mauve, pink, blue, peach) = theme.tones
    glow(mauve, 0.18f, 0.12f, 0.50f, 0.45f)
    glow(blue, 0.85f, 0.10f, 0.45f, 0.40f)
    glow(pink, 0.70f, 0.95f, 0.45f, 0.35f)
    glow(peach, 0.08f, 0.92f, 0.35f, 0.30f)
    glow(theme.text, 0.48f, 0.45f, 0.25f, 0.05f)
}

private fun DrawScope.retroSun(theme: Theme) {
    val (yellow, orange, red, dark) = theme.tones
    verticalSky(listOf(Color(0xFF1D2021), Color(0xFF282828), Color(0xFF3C2A1E), Color(0xFF4A2E1A)))
    val center = Offset(size.width * 0.72f, size.height * 0.62f)
    val radius = size.height * 0.30f
    glow(orange, 0.72f, 0.62f, 0.32f, 0.35f)
    clipRect(top = center.y - radius, bottom = center.y + radius) {
        drawCircle(
            Brush.verticalGradient(listOf(yellow, orange, red), center.y - radius, center.y + radius),
            radius,
            center,
        )
    }
    val bands = 7
    for (i in 0 until bands) {
        val y = center.y + radius * (0.05f + i * 0.14f)
        val h = radius * (0.02f + i * 0.012f)
        drawRect(Color(0xFF3C2A1E), Offset(center.x - radius, y), Size(radius * 2f, h))
    }
    ridge(3, 0.86f, 0.22f, Color(0xFF32302F), 6)
    ridge(5, 0.94f, 0.14f, dark, 9)
    drawRect(Color(0xFF1D2021), Offset(0f, size.height * 0.97f), Size(size.width, size.height * 0.03f))
}

private fun DrawScope.northernLights(theme: Theme) {
    val (green, teal, purple, slate) = theme.tones
    verticalSky(listOf(Color(0xFF1F232B), Color(0xFF2E3440), Color(0xFF3B4252)))
    stars(23, 110, theme.text, 0.6f)
    val bands = listOf(
        Triple(green, 0.28f, 0.0f),
        Triple(teal, 0.36f, 1.4f),
        Triple(purple, 0.22f, 2.6f),
    )
    bands.forEach { (color, centerY, phase) ->
        val path = Path().apply {
            val steps = 48
            moveTo(0f, size.height * centerY)
            for (i in 0..steps) {
                val t = i / steps.toFloat()
                val y = centerY + 0.06f * sin(t * 2f * PI.toFloat() * 1.3f + phase) + 0.025f * sin(t * 9f + phase)
                lineTo(size.width * t, size.height * y)
            }
            for (i in steps downTo 0) {
                val t = i / steps.toFloat()
                val y = centerY + 0.16f + 0.05f * sin(t * 2f * PI.toFloat() * 1.1f + phase + 0.6f)
                lineTo(size.width * t, size.height * y)
            }
            close()
        }
        drawPath(
            path,
            Brush.verticalGradient(
                listOf(color.copy(alpha = 0f), color.copy(alpha = 0.38f), color.copy(alpha = 0f)),
                size.height * (centerY - 0.08f),
                size.height * (centerY + 0.24f),
            ),
        )
    }
    ridge(31, 0.80f, 0.20f, Color(0xFF3B4252), 5)
    ridge(37, 0.90f, 0.14f, slate, 8)
    ridge(41, 0.98f, 0.08f, Color(0xFF2A2F3A), 11)
}

private fun DrawScope.forest(theme: Theme) {
    val (green, aqua, gold, deep) = theme.tones
    verticalSky(listOf(Color(0xFF232A2E), Color(0xFF2D353B), Color(0xFF3D484D), Color(0xFF475258)))
    glow(gold, 0.78f, 0.30f, 0.30f, 0.25f)
    drawCircle(gold.copy(alpha = 0.55f), size.height * 0.06f, Offset(size.width * 0.78f, size.height * 0.30f))
    val layers = listOf(
        Triple(Color(0xFF3D484D), 0.62f, 0.10f),
        Triple(Color(0xFF343F44), 0.72f, 0.13f),
        Triple(Color(0xFF2B3439), 0.84f, 0.16f),
        Triple(deep, 0.95f, 0.19f),
    )
    layers.forEachIndexed { index, (color, base, tall) ->
        val random = Random(50 + index)
        drawRect(color, Offset(0f, size.height * base), Size(size.width, size.height * (1f - base)))
        var x = -size.width * 0.02f
        while (x < size.width * 1.02f) {
            val h = size.height * tall * (0.6f + random.nextFloat() * 0.6f)
            val w = h * 0.42f
            val path = Path().apply {
                moveTo(x, size.height * base + 2f)
                lineTo(x + w / 2f, size.height * base - h)
                lineTo(x + w, size.height * base + 2f)
                close()
            }
            drawPath(path, color)
            x += w * (0.45f + random.nextFloat() * 0.5f)
        }
        if (index == 1) {
            drawRect(
                Brush.verticalGradient(
                    listOf(aqua.copy(alpha = 0f), aqua.copy(alpha = 0.06f), aqua.copy(alpha = 0f)),
                    size.height * (base - 0.08f),
                    size.height * (base + 0.06f),
                ),
            )
        }
    }
    glow(green, 0.2f, 1.0f, 0.4f, 0.12f)
}

private fun DrawScope.wave(theme: Theme) {
    val (navy, steel, blue, red) = theme.tones
    verticalSky(listOf(Color(0xFF16161D), Color(0xFF1F1F28), Color(0xFF2A2A37)))
    glow(red, 0.80f, 0.26f, 0.22f, 0.30f)
    drawCircle(red.copy(alpha = 0.85f), size.height * 0.12f, Offset(size.width * 0.80f, size.height * 0.26f))
    val layers = listOf(
        listOf(0.55f, 0.05f, 2.2f, 0.0f),
        listOf(0.66f, 0.06f, 1.7f, 1.1f),
        listOf(0.78f, 0.07f, 1.3f, 2.3f),
        listOf(0.90f, 0.05f, 2.6f, 0.7f),
    )
    val colors = listOf(navy, steel, Color(0xFF223249), Color(0xFF16161D))
    layers.forEachIndexed { index, (base, amp, freq, phase) ->
        val path = Path().apply {
            moveTo(0f, size.height)
            val steps = 64
            for (i in 0..steps) {
                val t = i / steps.toFloat()
                val y = base - amp * sin(t * 2f * PI.toFloat() * freq + phase) - amp * 0.35f * sin(t * 13f + phase)
                lineTo(size.width * t, size.height * y)
            }
            lineTo(size.width, size.height)
            close()
        }
        drawPath(path, colors[index])
        val random = Random(70 + index)
        repeat(40) {
            val t = random.nextFloat()
            val y = base - amp * sin(t * 2f * PI.toFloat() * freq + phase) - amp * 0.35f * sin(t * 13f + phase)
            drawCircle(
                Color(0xFFDCD7BA).copy(alpha = 0.18f + random.nextFloat() * 0.3f),
                size.minDimension * (0.002f + random.nextFloat() * 0.004f),
                Offset(size.width * t, size.height * y),
            )
        }
    }
    glow(blue, 0.15f, 0.65f, 0.35f, 0.12f)
}

private fun DrawScope.moon(theme: Theme) {
    val (rose, iris, foam, overlay) = theme.tones
    verticalSky(listOf(Color(0xFF191724), Color(0xFF1F1D2E), Color(0xFF26233A)))
    stars(5, 160, theme.text, 0.8f)
    glow(rose, 0.22f, 0.28f, 0.30f, 0.30f)
    drawCircle(Color(0xFFF2E3DF), size.height * 0.11f, Offset(size.width * 0.22f, size.height * 0.28f))
    drawCircle(Color(0xFF191724).copy(alpha = 0.9f), size.height * 0.10f, Offset(size.width * 0.245f, size.height * 0.26f))
    glow(iris, 0.85f, 0.85f, 0.45f, 0.25f)
    glow(foam, 0.55f, 1.05f, 0.35f, 0.15f)
    ridge(13, 0.86f, 0.12f, overlay, 4, sharp = false)
    ridge(17, 0.95f, 0.10f, Color(0xFF1F1D2E), 6, sharp = false)
}

private fun DrawScope.matte(theme: Theme) {
    val (amber, _, gray, _) = theme.tones
    val step = size.width / 48f
    var x = 0f
    while (x < size.width) {
        drawRect(Color.White.copy(alpha = 0.018f), Offset(x, 0f), Size(1f, size.height))
        x += step
    }
    var y = 0f
    while (y < size.height) {
        drawRect(Color.White.copy(alpha = 0.018f), Offset(0f, y), Size(size.width, 1f))
        y += step
    }
    glow(amber, 1.0f, 0.0f, 0.45f, 0.14f)
    glow(gray, 0.0f, 1.0f, 0.40f, 0.06f)
}
