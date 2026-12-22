package io.github.octoclonius.libreauto.launcher.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.LayoutDirection
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class HomeScreenTest {

    private val home = Rect(80f, 0f, 800f, 480f)

    @Test
    fun theRightEdgeLeadsToTheNextPage() {
        assertEquals(1, directionAt(790f, LayoutDirection.Ltr))
        assertEquals(-1, directionAt(90f, LayoutDirection.Ltr))
    }

    @Test
    fun theLeftEdgeLeadsToTheNextPageInRightToLeftLanguages() {
        assertEquals(1, directionAt(90f, LayoutDirection.Rtl))
        assertEquals(-1, directionAt(790f, LayoutDirection.Rtl))
    }

    @Test
    fun awayFromTheEdgesThePageStays() {
        for (direction in LayoutDirection.entries) {
            assertEquals(0, directionAt(400f, direction))
            assertEquals(0, directionAt(40f, direction))
        }
    }

    private fun directionAt(x: Float, layoutDirection: LayoutDirection): Int =
        edgeDirection(Offset(x, 240f), home, edge = 24f, layoutDirection)
}
