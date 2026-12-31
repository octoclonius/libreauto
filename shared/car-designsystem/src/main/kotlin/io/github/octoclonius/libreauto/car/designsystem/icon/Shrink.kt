package io.github.octoclonius.libreauto.car.designsystem.icon

import android.graphics.Bitmap
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private const val CATMULL_ROM = -0.5f
private const val CATMULL_ROM_REACH = 2
private const val CHANNELS = 4
private const val MAX_VALUE = 255
private val LIGHT = FloatArray(MAX_VALUE + 1) { light(it.toFloat() / MAX_VALUE) }

private class Weights(val first: Int, val values: FloatArray)

internal fun Bitmap.shrinkTo(size: Int): Bitmap {
    val pixels = shrink(width, size) { y, row -> getPixels(row, 0, width, 0, y, width, 1) }
    return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
}

internal fun shrink(from: Int, to: Int, readRow: (y: Int, row: IntArray) -> Unit): IntArray {
    val weights = weights(from, to)
    val rows = shrinkRows(from, weights, readRow)
    val pixels = ByteBuffer.allocate(to * to * Int.SIZE_BYTES)
    val sums = FloatArray(CHANNELS)
    for (row in rows) {
        for (column in weights) {
            sums.fill(0f)
            column.values.forEachIndexed { i, weight ->
                val pixel = (column.first + i) * CHANNELS
                for (channel in 0 until CHANNELS) sums[channel] += row[pixel + channel] * weight
            }
            val alpha = sums[0]
            pixels.put(toByte(alpha))
            for (channel in 1 until CHANNELS) {
                pixels.put(toByte(if (alpha > 0) stored(sums[channel] / alpha) else 0f))
            }
        }
    }
    pixels.rewind()
    return IntArray(to * to).also { pixels.asIntBuffer().get(it) }
}

private fun shrinkRows(
    from: Int,
    weights: List<Weights>,
    readRow: (y: Int, row: IntArray) -> Unit,
): List<FloatArray> {
    val rows = weights.map { FloatArray(from * CHANNELS) }
    val pixels = IntArray(from)
    val bytes = ByteBuffer.allocate(from * Int.SIZE_BYTES)
    val line = FloatArray(from * CHANNELS)
    for (y in 0 until from) {
        readRow(y, pixels)
        bytes.asIntBuffer().put(pixels)
        readLight(bytes.array(), line)
        weights.forEachIndexed { i, target ->
            if (y - target.first in target.values.indices) {
                rows[i].add(line, target.values[y - target.first])
            }
        }
    }
    return rows
}

private fun readLight(argb: ByteArray, line: FloatArray) {
    for (pixel in argb.indices step CHANNELS) {
        val alpha = argb[pixel].toUByte().toFloat() / MAX_VALUE
        line[pixel] = alpha
        for (color in pixel + 1 until pixel + CHANNELS) {
            line[color] = LIGHT[argb[color].toUByte().toInt()] * alpha
        }
    }
}

private fun FloatArray.add(line: FloatArray, weight: Float) {
    for (i in indices) this[i] += line[i] * weight
}

private fun weights(from: Int, to: Int): List<Weights> {
    val scale = from.toFloat() / to
    val reach = CATMULL_ROM_REACH * scale
    return List(to) { target ->
        val center = (target + 0.5f) * scale
        val first = floor(center - reach).toInt().coerceAtLeast(0)
        val end = ceil(center + reach).toInt().coerceAtMost(from)
        val values = FloatArray(end - first) { catmullRom((first + it + 0.5f - center) / scale) }
        val sum = values.sum()
        Weights(first, FloatArray(values.size) { values[it] / sum })
    }
}

private fun catmullRom(distance: Float): Float {
    val x = abs(distance)
    val a = CATMULL_ROM
    return when {
        x < 1 -> ((a + 2) * x - (a + 3)) * x * x + 1
        x < CATMULL_ROM_REACH -> ((a * x - 5 * a) * x + 8 * a) * x - 4 * a
        else -> 0f
    }
}

private fun light(stored: Float): Float = ColorSpaces.Srgb.eotf(stored.toDouble()).toFloat()

private fun stored(light: Float): Float = ColorSpaces.Srgb.oetf(light.toDouble()).toFloat()

private fun toByte(value: Float): Byte = (value.coerceIn(0f, 1f) * MAX_VALUE).roundToInt().toByte()
