package io.github.octoclonius.libreauto.images

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ResizeTest {

    private val black = 0xFF000000.toInt()
    private val white = 0xFFFFFFFF.toInt()
    private val halfTheLight = 0xFFBCBCBC.toInt()
    private val orange = 0xFFFF8000.toInt()

    private fun resized(from: Int, to: Int, color: (x: Int, y: Int) -> Int): IntArray =
        resize(from, from, to, to) { y, row -> for (x in row.indices) row[x] = color(x, y) }

    @Test
    fun aPlainColorStaysTheSame() {
        for (color in listOf(black, white, orange, 0x80FF8000.toInt(), 0)) {
            assertArrayEquals(IntArray(7 * 7) { color }, resized(64, 7) { _, _ -> color })
        }
    }

    @Test
    fun finePatternsKeepTheirLightNotTheirStoredValue() {
        val pixels = resized(64, 4) { x, y -> if ((x + y) % 2 == 0) black else white }

        for (pixel in listOf(5, 6, 9, 10)) assertEquals(halfTheLight, pixels[pixel])
    }

    @Test
    fun theSameSizeChangesNothing() {
        val picture = { x: Int, y: Int -> if (x > y) orange else white }

        assertArrayEquals(IntArray(8 * 8) { picture(it % 8, it / 8) }, resized(8, 8, picture))
    }

    @Test
    fun transparentPixelsDoNotTintTheEdge() {
        val pixels = resized(64, 4) { x, _ -> if (x < 24) orange else 0x000000FF }

        for (pixel in pixels.filter { it ushr 24 != 0 }) assertEquals(0xFF8000, pixel and 0xFFFFFF)
    }

    @Test
    fun rowsAndColumnsAreTreatedAlike() {
        val upright = resized(60, 7) { x, _ -> if (x < 25) black else white }
        val flat = resized(60, 7) { _, y -> if (y < 25) black else white }

        assertArrayEquals(upright, IntArray(7 * 7) { flat[it % 7 * 7 + it / 7] })
    }

    @Test
    fun widthAndHeightChangeIndependently() {
        val pixels =
            resize(64, 48, 8, 3) { _, row ->
                for (x in row.indices) row[x] = if (x < 32) black else white
            }

        assertEquals(8 * 3, pixels.size)
        for (y in 0 until 3) {
            assertEquals(black, pixels[y * 8])
            assertEquals(white, pixels[y * 8 + 7])
        }
    }

    @Test
    fun enlargingKeepsPlainColorsAndEdgesInPlace() {
        assertArrayEquals(IntArray(9 * 9) { orange }, resized(4, 9) { _, _ -> orange })

        val pixels = resized(4, 16) { x, _ -> if (x < 2) black else white }

        assertEquals(black, pixels[0])
        assertEquals(0xFF9F9F9F.toInt(), pixels[7])
        assertEquals(white, pixels[15])
    }
}
