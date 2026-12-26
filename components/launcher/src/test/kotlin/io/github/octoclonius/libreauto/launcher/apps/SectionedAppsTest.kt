package io.github.octoclonius.libreauto.launcher.apps

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class SectionedAppsTest {

    private class Apps(override val size: Int) : AbstractList<PhoneApp>() {
        override fun get(index: Int): PhoneApp = error("Only the number of apps matters here")
    }

    private val grid =
        SectionedApps(
            listOf(
                AppSection("A", Apps(3)),
                AppSection("B", Apps(0)),
                AppSection("C", Apps(1)),
                AppSection("D", Apps(2)),
            )
        )

    @Test
    fun anItemBelongsToTheSectionItIsIn() {
        assertEquals(listOf(0, 0, 0, 2, 3, 3), (0..5).map(grid::sectionIndexOfItem))
    }

    @Test
    fun anItemPastTheEndBelongsToTheLastSection() {
        assertEquals(3, grid.sectionIndexOfItem(6))
    }

    @Test
    fun aSectionStartsAtItsFirstItem() {
        assertEquals(0, grid.firstItemOf(0))
        assertEquals(3, grid.firstItemOf(2))
        assertEquals(4, grid.firstItemOf(3))
    }

    @Test
    fun aSectionWithoutAppsHasNoItem() {
        assertNull(grid.firstItemOf(1))
    }

    @Test
    fun withoutAppsThereAreNoSections() {
        val empty = SectionedApps(listOf(AppSection("A", Apps(0))))
        assertNull(empty.sectionIndexOfItem(0))
    }
}
