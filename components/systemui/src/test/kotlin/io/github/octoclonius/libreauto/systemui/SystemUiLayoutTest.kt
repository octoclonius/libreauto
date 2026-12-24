package io.github.octoclonius.libreauto.systemui

import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SystemUiLayoutTest {

    private val noInsets = ScreenInsets(0, 0, 0, 0)
    private val apps = ScreenRect(1, 2, 3, 4)

    private fun geometry(
        width: Int,
        height: Int,
        densityDpi: Int = 160,
        isDriverOnRight: Boolean = false,
        stableInsets: ScreenInsets = noInsets,
        safeInsets: ScreenInsets = stableInsets,
    ) = CarGeometry(width, height, densityDpi, isDriverOnRight, stableInsets, safeInsets)

    private fun layout(geometry: CarGeometry) = systemUiLayout(geometry, apps)

    @Test
    fun theAppsAreWhereLibreAutoPutThem() {
        assertEquals(apps, layout(geometry(800, 480)).apps)
    }

    @Test
    fun aWideScreenHasTheRailOnTheLeftForALeftHandDriveCar() {
        val layout = layout(geometry(800, 480))
        assertEquals(RailSide.Left, layout.railSide)
        assertEquals(ScreenRect(0, 0, RAIL_THICKNESS_DP, 480), layout.rail)
    }

    @Test
    fun aWideScreenHasTheRailOnTheRightForARightHandDriveCar() {
        val layout = layout(geometry(800, 480, isDriverOnRight = true))
        assertEquals(RailSide.Right, layout.railSide)
        assertEquals(ScreenRect(800 - RAIL_THICKNESS_DP, 0, 800, 480), layout.rail)
    }

    @Test
    fun aPortraitScreenHasTheRailAtTheBottom() {
        val layout = layout(geometry(720, 1280))
        assertEquals(RailSide.Bottom, layout.railSide)
        assertEquals(ScreenRect(0, 1280 - RAIL_THICKNESS_DP, 720, 1280), layout.rail)
    }

    @Test
    fun theRailGoesToTheBottomWhenTheRestWouldBeSquare() {
        assertEquals(RailSide.Bottom, layout(geometry(480 + RAIL_THICKNESS_DP, 480)).railSide)
        assertEquals(RailSide.Left, layout(geometry(480 + RAIL_THICKNESS_DP + 1, 480)).railSide)
    }

    @Test
    fun theRailIsThickerOnADenserScreen() {
        val layout = layout(geometry(1920, 1080, densityDpi = 320))
        assertEquals(ScreenRect(0, 0, RAIL_THICKNESS_DP * 2, 1080), layout.rail)
    }

    @Test
    fun theRailStaysInsideTheInsets() {
        val layout = layout(geometry(800, 480, stableInsets = ScreenInsets(30, 10, 40, 20)))
        assertEquals(ScreenRect(30, 10, 30 + RAIL_THICKNESS_DP, 460), layout.rail)
    }

    @Test
    fun aRailOnTheRightStaysInsideTheInsets() {
        val insets = ScreenInsets(30, 10, 40, 20)
        val layout = layout(geometry(800, 480, isDriverOnRight = true, stableInsets = insets))
        assertEquals(ScreenRect(760 - RAIL_THICKNESS_DP, 10, 760, 460), layout.rail)
    }

    @Test
    fun aRailAtTheBottomStaysInsideTheInsets() {
        val layout = layout(geometry(720, 1280, stableInsets = ScreenInsets(30, 10, 40, 20)))
        assertEquals(ScreenRect(30, 1260 - RAIL_THICKNESS_DP, 680, 1260), layout.rail)
    }

    @Test
    fun theRailSideFollowsTheStableInsets() {
        val insets = ScreenInsets(130, 0, 130, 0)
        assertEquals(RailSide.Bottom, layout(geometry(800, 480, stableInsets = insets)).railSide)
    }

    @Test
    fun theSafeInsetsDontMoveTheRail() {
        val geometry = geometry(800, 480, safeInsets = ScreenInsets(130, 0, 130, 0))
        assertEquals(RailSide.Left, layout(geometry).railSide)
        assertEquals(ScreenInsets(RAIL_THICKNESS_DP, 0, 0, 0), providedInsets(geometry))
    }

    @Test
    fun safeInsetsOverTheWholeRailLeaveItEmpty() {
        val layout = layout(geometry(800, 480, safeInsets = ScreenInsets(130, 0, 130, 0)))
        assertEquals(ScreenRect(130, 0, 130, 480), layout.rail)
    }

    @Test
    fun safeInsetsNarrowTheRailWithoutMovingItsEdge() {
        val layout =
            layout(
                geometry(
                    800,
                    480,
                    stableInsets = ScreenInsets(20, 0, 0, 0),
                    safeInsets = ScreenInsets(50, 10, 0, 0),
                )
            )
        assertEquals(ScreenRect(50, 10, 20 + RAIL_THICKNESS_DP, 480), layout.rail)
    }

    @Test
    fun theRailProvidesItsStripAsInsets() {
        assertEquals(
            ScreenInsets(30 + RAIL_THICKNESS_DP, 0, 0, 0),
            providedInsets(geometry(800, 480, stableInsets = ScreenInsets(30, 0, 0, 0))),
        )
        assertEquals(
            ScreenInsets(0, 0, RAIL_THICKNESS_DP, 0),
            providedInsets(geometry(800, 480, isDriverOnRight = true)),
        )
        assertEquals(
            ScreenInsets(0, 0, 0, RAIL_THICKNESS_DP),
            providedInsets(geometry(720, 1280)),
        )
    }
}
