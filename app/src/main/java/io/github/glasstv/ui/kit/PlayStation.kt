package io.github.glasstv.ui.kit

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader

class PlayStationArt private constructor() {
    private val paths = ArrayList<Path>()
    private val paints = ArrayList<Paint>()

    fun draw(canvas: Canvas) {
        for (index in paths.indices) canvas.drawPath(paths[index], paints[index])
    }

    private fun add(path: Path, paint: Paint) {
        paths.add(path)
        paints.add(paint)
    }

    private fun fill(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        this.color = color
    }

    private fun line(color: Int, width: Float): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        this.color = color
    }

    private fun backdrop(width: Float, height: Float) {
        val area = Path().apply { addRect(0f, 0f, width, height, Path.Direction.CW) }
        add(
            area,
            Paint().apply {
                isDither = true
                shader = LinearGradient(
                    0f,
                    0f,
                    width,
                    height,
                    intArrayOf(BLUE_DEEP, BLUE, BLUE_LIGHT),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP,
                )
            },
        )
        add(
            area,
            Paint().apply {
                isDither = true
                shader = RadialGradient(
                    width * 0.22f,
                    0f,
                    width * 0.85f,
                    intArrayOf(0x47FFFFFF, 0x14FFFFFF, 0x00FFFFFF),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP,
                )
            },
        )
    }

    private fun halo(centerX: Float, centerY: Float, radius: Float, color: Int, width: Float) {
        add(Path().apply { addCircle(centerX, centerY, radius, Path.Direction.CW) }, line(color, width))
        add(Path().apply { addCircle(centerX, centerY, radius * 1.32f, Path.Direction.CW) }, line(color, width * 0.6f))
    }

    private fun gamepad(centerX: Float, centerY: Float, height: Float, flat: Boolean, ink: Int, quiet: Int) {
        val unit = height / UNIT_HEIGHT
        val place = Matrix().apply {
            setScale(unit, unit)
            postTranslate(centerX - UNIT_WIDTH / 2f * unit, centerY - UNIT_HEIGHT / 2f * unit)
        }
        val body = Path().apply {
            moveTo(42f, 8f)
            lineTo(118f, 8f)
            cubicTo(144f, 8f, 157f, 30f, 158f, 56f)
            cubicTo(159f, 80f, 154f, 96f, 139f, 96f)
            cubicTo(127f, 96f, 121f, 85f, 113f, 74f)
            lineTo(47f, 74f)
            cubicTo(39f, 85f, 33f, 96f, 21f, 96f)
            cubicTo(6f, 96f, 1f, 80f, 2f, 56f)
            cubicTo(3f, 30f, 16f, 8f, 42f, 8f)
            close()
        }
        val pad = Path().apply {
            addRoundRect(37f, 26f, 47f, 54f, 2.5f, 2.5f, Path.Direction.CW)
            addRoundRect(28f, 35f, 56f, 45f, 2.5f, 2.5f, Path.Direction.CW)
        }
        val keys = listOf(
            Path().apply { addCircle(122f, 28f, 5.5f, Path.Direction.CW) },
            Path().apply { addCircle(134f, 40f, 5.5f, Path.Direction.CW) },
            Path().apply { addCircle(122f, 52f, 5.5f, Path.Direction.CW) },
            Path().apply { addCircle(110f, 40f, 5.5f, Path.Direction.CW) },
        )
        val sticks = Path().apply {
            addCircle(64f, 58f, 9f, Path.Direction.CW)
            addCircle(96f, 58f, 9f, Path.Direction.CW)
        }
        val light = Path().apply { addRoundRect(68f, 17f, 92f, 22f, 2.5f, 2.5f, Path.Direction.CW) }
        (listOf(body, pad, sticks, light) + keys).forEach { it.transform(place) }
        if (flat) {
            val width = (unit * 2.2f).coerceAtLeast(2f)
            add(body, line(ink, width))
            add(pad, line(FLAT_TONES[2], width))
            add(sticks, line(quiet, width))
            add(light, line(FLAT_TONES[2], width))
            keys.forEachIndexed { index, key -> add(key, line(FLAT_TONES[index], width)) }
        } else {
            val top = centerY - height / 2f
            val shadow = Path().apply {
                addOval(
                    centerX - 62f * unit,
                    centerY + 50f * unit,
                    centerX + 62f * unit,
                    centerY + 60f * unit,
                    Path.Direction.CW,
                )
            }
            val shell = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                isDither = true
                shader = LinearGradient(
                    0f,
                    top,
                    0f,
                    top + height,
                    intArrayOf(0xFFFFFFFF.toInt(), 0xFFF1F5FB.toInt(), 0xFFC9D6EA.toInt()),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            val detail = 0xFF141925.toInt()
            add(shadow, fill(0x38000814))
            add(body, shell)
            add(pad, fill(detail))
            add(sticks, fill(detail))
            add(light, fill(0xFF6FC3FF.toInt()))
            keys.forEach { add(it, line(detail, (unit * 2.4f).coerceAtLeast(1.5f))) }
        }
    }

    companion object {
        const val BLUE_DEEP = 0xFF00439C.toInt()
        const val BLUE = 0xFF0070D1.toInt()
        const val BLUE_LIGHT = 0xFF00A3E8.toInt()
        private const val UNIT_WIDTH = 160f
        private const val UNIT_HEIGHT = 104f
        private val FLAT_TONES = intArrayOf(
            0xFF9ECE6A.toInt(),
            0xFFF7768E.toInt(),
            0xFF7AA2F7.toInt(),
            0xFFBB9AF7.toInt(),
        )

        fun card(width: Float, height: Float, flat: Boolean): PlayStationArt = PlayStationArt().apply {
            if (flat) {
                gamepad(width * 0.5f, height * 0.5f, height * 0.46f, true, 0xFFC0CAF5.toInt(), 0xFF565F89.toInt())
            } else {
                backdrop(width, height)
                halo(width * 0.5f, height * 0.5f, height * 0.36f, 0x26FFFFFF, (height * 0.012f).coerceAtLeast(1f))
                gamepad(width * 0.5f, height * 0.5f, height * 0.42f, false, 0, 0)
            }
        }

        fun hero(width: Float, height: Float, flat: Boolean, ink: Int, quiet: Int): PlayStationArt =
            PlayStationArt().apply {
                val strength = if (flat) quiet and 0x00FFFFFF or 0x59000000 else 0x1FFFFFFF
                halo(width * 0.72f, height * 0.33f, height * 0.2f, strength, (height * 0.003f).coerceAtLeast(1.5f))
                gamepad(width * 0.72f, height * 0.33f, height * 0.22f, flat, ink, quiet)
            }
    }
}
