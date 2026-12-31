package io.github.octoclonius.libreauto.car.designsystem.icon

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ShrinkTest {

    private val black = 0xFF000000.toInt()
    private val white = 0xFFFFFFFF.toInt()
    private val halfTheLight = 0xFFBCBCBC.toInt()
    private val orange = 0xFFFF8000.toInt()

    private fun shrunk(from: Int, to: Int, color: (x: Int, y: Int) -> Int): IntArray =
        shrink(from, to) { y, row -> for (x in row.indices) row[x] = color(x, y) }

    @Test
    fun aPlainColorStaysTheSame() {
        for (color in listOf(black, white, orange, 0x80FF8000.toInt(), 0)) {
            assertArrayEquals(IntArray(7 * 7) { color }, shrunk(64, 7) { _, _ -> color })
        }
    }

    @Test
    fun finePatternsKeepTheirLightNotTheirStoredValue() {
        val pixels = shrunk(64, 4) { x, y -> if ((x + y) % 2 == 0) black else white }

        for (pixel in listOf(5, 6, 9, 10)) assertEquals(halfTheLight, pixels[pixel])
    }

    @Test
    fun theSameSizeChangesNothing() {
        val picture = { x: Int, y: Int -> if (x > y) orange else white }

        assertArrayEquals(IntArray(8 * 8) { picture(it % 8, it / 8) }, shrunk(8, 8, picture))
    }

    @Test
    fun transparentPixelsDoNotTintTheEdge() {
        val pixels = shrunk(64, 4) { x, _ -> if (x < 24) orange else 0x000000FF }

        for (pixel in pixels.filter { it ushr 24 != 0 }) assertEquals(0xFF8000, pixel and 0xFFFFFF)
    }

    @Test
    fun rowsAndColumnsAreTreatedAlike() {
        val upright = shrunk(60, 7) { x, _ -> if (x < 25) black else white }
        val flat = shrunk(60, 7) { _, y -> if (y < 25) black else white }

        assertArrayEquals(upright, IntArray(7 * 7) { flat[it % 7 * 7 + it / 7] })
    }
}
