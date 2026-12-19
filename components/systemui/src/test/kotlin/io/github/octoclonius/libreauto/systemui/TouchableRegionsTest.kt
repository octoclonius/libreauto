package io.github.octoclonius.libreauto.systemui

import io.github.octoclonius.libreauto.car.api.NO_INSETS
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TouchableRegionsTest {

    private val rail = ScreenRect(0, 0, 80, 480)
    private val apps = ScreenRect(80, 0, 800, 480)
    private val layout =
        SystemUiLayout(false, RailSide.Left, rail, NO_INSETS, ScreenInsets(80, 0, 0, 0), apps)
    private val popUp = ScreenRect(200, 10, 680, 90)

    @Test
    fun onlyTheRailTakesTouchesWhenNothingIsOpen() {
        assertEquals(listOf(rail), touchableRegions(layout, false, false, false, null))
    }

    @Test
    fun theAppsAreaTakesTouchesWhileSomethingCoversOrWatchesIt() {
        assertEquals(listOf(rail, apps), touchableRegions(layout, true, false, false, null))
        assertEquals(listOf(rail, apps), touchableRegions(layout, false, true, false, null))
        assertEquals(listOf(rail, apps), touchableRegions(layout, false, false, true, null))
    }

    @Test
    fun aPopUpTakesTouchesOnlyWhereItIs() {
        assertEquals(listOf(rail, popUp), touchableRegions(layout, false, false, false, popUp))
    }
}
