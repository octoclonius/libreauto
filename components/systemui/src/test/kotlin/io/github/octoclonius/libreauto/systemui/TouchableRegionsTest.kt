package io.github.octoclonius.libreauto.systemui

import android.graphics.Rect
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TouchableRegionsTest {

    private val rail = Rect(0, 0, 80, 480)
    private val apps = Rect(80, 0, 800, 480)
    private val layout = SystemUiLayout(false, RailSide.Left, rail, apps)
    private val popUp = Rect(200, 10, 680, 90)

    @Test
    fun nothingOverTheAppsTakesTouchesWhenNothingIsOpen() {
        assertEquals(emptyList<Rect>(), touchableRegions(layout, false, false, false, null))
    }

    @Test
    fun theAppsAreaTakesTouchesWhileSomethingCoversOrWatchesIt() {
        assertEquals(listOf(apps), touchableRegions(layout, true, false, false, null))
        assertEquals(listOf(apps), touchableRegions(layout, false, true, false, null))
        assertEquals(listOf(apps), touchableRegions(layout, false, false, true, null))
    }

    @Test
    fun aPopUpTakesTouchesOnlyWhereItIs() {
        assertEquals(listOf(popUp), touchableRegions(layout, false, false, false, popUp))
    }
}
