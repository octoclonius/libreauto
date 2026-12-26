package io.github.octoclonius.libreauto.car.designsystem.layout

import androidx.compose.ui.unit.dp
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SpacedItemsTest {

    @Test
    fun theLastItemNeedsNoGapBehindIt() {
        assertEquals(3, fittingCount(320.dp, 100.dp, 10.dp))
        assertEquals(2, fittingCount(319.dp, 100.dp, 10.dp))
    }

    @Test
    fun nothingFitsIntoLessThanOneItem() {
        assertEquals(1, fittingCount(100.dp, 100.dp, 10.dp))
        assertEquals(0, fittingCount(99.dp, 100.dp, 10.dp))
    }

    @Test
    fun gapsAreOnlyBetweenItems() {
        assertEquals(0.dp, spacedLength(0, 100.dp, 10.dp))
        assertEquals(100.dp, spacedLength(1, 100.dp, 10.dp))
        assertEquals(320.dp, spacedLength(3, 100.dp, 10.dp))
    }
}
