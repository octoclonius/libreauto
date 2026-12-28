package io.github.octoclonius.libreauto.launcher.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class HomeDragTest {

    private val cells =
        mapOf(
            0 to Rect(0f, 0f, 100f, 100f),
            1 to Rect(120f, 0f, 220f, 100f),
            2 to Rect(0f, 120f, 100f, 220f),
        )

    @Test
    fun aDropOnACellTakesIt() {
        assertEquals(1, nearestCell(cells, Offset(200f, 50f)))
    }

    @Test
    fun aDropBetweenTwoCellsTakesTheNearerOne() {
        assertEquals(0, nearestCell(cells, Offset(109f, 50f)))
        assertEquals(1, nearestCell(cells, Offset(111f, 50f)))
    }

    @Test
    fun aDropOutsideTheCellsTakesTheNearestOne() {
        assertEquals(2, nearestCell(cells, Offset(50f, 400f)))
    }

    @Test
    fun cellsThatAreNotOnTheScreenAreLeftOut() {
        assertEquals(1, nearestCell(cells + (0 to Rect.Zero), Offset(20f, 10f)))
        assertNull(nearestCell(mapOf(0 to Rect.Zero), Offset(10f, 10f)))
    }

    @Test
    fun aDropOnACellGoesBeforeTheAppShownThere() {
        assertEquals(1, dropIndex(listOf(0, 1, 2, 3), null, 1))
        assertEquals(2, dropIndex(listOf(0, 1, 2, 3), 0, 2))
        assertEquals(1, dropIndex(listOf(0, 1, 2, 3), 3, 1))
    }

    @Test
    fun aDropPastTheLastAppGoesRightAfterIt() {
        assertEquals(4, dropIndex(listOf(0, 1, 2, 3), null, 9))
        assertEquals(3, dropIndex(listOf(0, 1, 2, 3), 0, 9))
        assertEquals(0, dropIndex(emptyList(), null, 0))
    }

    @Test
    fun aDropSkipsAppsTheHomeDoesNotShow() {
        assertEquals(2, dropIndex(listOf(0, 2, 3), null, 1))
        assertEquals(2, dropIndex(listOf(0, 2, 3), 0, 1))
        assertEquals(3, dropIndex(listOf(0, 2, 3), 0, 9))
    }
}
