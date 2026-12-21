package io.github.octoclonius.libreauto.systemui

import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.NO_INSETS
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SystemUiLayoutTest {

    private fun geometry(
        width: Int,
        height: Int,
        densityDpi: Int = 160,
        isDriverOnRight: Boolean = false,
        stableInsets: ScreenInsets = NO_INSETS,
        contentInsets: ScreenInsets = NO_INSETS,
        cutouts: List<ScreenRect> = emptyList(),
    ) =
        CarGeometry(
            width,
            height,
            densityDpi,
            isDriverOnRight,
            stableInsets,
            contentInsets,
            cutouts,
        )

    @Test
    fun aWideScreenHasTheRailOnTheLeftForALeftHandDriveCar() {
        val layout = systemUiLayout(geometry(800, 480))
        assertEquals(RailSide.Left, layout.railSide)
        assertEquals(ScreenRect(0, 0, RAIL_THICKNESS_DP, 480), layout.rail)
        assertEquals(ScreenRect(RAIL_THICKNESS_DP, 0, 800, 480), layout.apps)
    }

    @Test
    fun aWideScreenHasTheRailOnTheRightForARightHandDriveCar() {
        val layout = systemUiLayout(geometry(800, 480, isDriverOnRight = true))
        assertEquals(RailSide.Right, layout.railSide)
        assertEquals(ScreenRect(800 - RAIL_THICKNESS_DP, 0, 800, 480), layout.rail)
        assertEquals(ScreenRect(0, 0, 800 - RAIL_THICKNESS_DP, 480), layout.apps)
    }

    @Test
    fun aPortraitScreenHasTheRailAtTheBottom() {
        val layout = systemUiLayout(geometry(720, 1280))
        assertEquals(RailSide.Bottom, layout.railSide)
        assertEquals(ScreenRect(0, 1280 - RAIL_THICKNESS_DP, 720, 1280), layout.rail)
        assertEquals(ScreenRect(0, 0, 720, 1280 - RAIL_THICKNESS_DP), layout.apps)
    }

    @Test
    fun theRailGoesToTheBottomWhenTheRestWouldBeSquare() {
        assertEquals(
            RailSide.Bottom,
            systemUiLayout(geometry(480 + RAIL_THICKNESS_DP, 480)).railSide,
        )
        assertEquals(
            RailSide.Left,
            systemUiLayout(geometry(480 + RAIL_THICKNESS_DP + 1, 480)).railSide,
        )
    }

    @Test
    fun theRailIsThickerOnADenserScreen() {
        val layout = systemUiLayout(geometry(1920, 1080, densityDpi = 320))
        assertEquals(ScreenRect(0, 0, RAIL_THICKNESS_DP * 2, 1080), layout.rail)
    }

    @Test
    fun theRailStaysInsideTheInsets() {
        val insets = ScreenInsets(30, 10, 40, 20)
        val layout =
            systemUiLayout(geometry(800, 480, stableInsets = insets, contentInsets = insets))
        assertEquals(ScreenRect(30, 10, 30 + RAIL_THICKNESS_DP, 460), layout.rail)
        assertEquals(ScreenRect(30 + RAIL_THICKNESS_DP, 10, 760, 460), layout.apps)
    }

    @Test
    fun aRailOnTheRightStaysInsideTheInsets() {
        val insets = ScreenInsets(30, 10, 40, 20)
        val layout =
            systemUiLayout(
                geometry(
                    800,
                    480,
                    isDriverOnRight = true,
                    stableInsets = insets,
                    contentInsets = insets,
                )
            )
        assertEquals(ScreenRect(760 - RAIL_THICKNESS_DP, 10, 760, 460), layout.rail)
    }

    @Test
    fun aRailAtTheBottomStaysInsideTheInsets() {
        val insets = ScreenInsets(30, 10, 40, 20)
        val layout =
            systemUiLayout(geometry(720, 1280, stableInsets = insets, contentInsets = insets))
        assertEquals(ScreenRect(30, 1260 - RAIL_THICKNESS_DP, 680, 1260), layout.rail)
    }

    @Test
    fun theRailSideFollowsTheStableContentArea() {
        val insets = ScreenInsets(130, 0, 130, 0)
        assertEquals(
            RailSide.Bottom,
            systemUiLayout(geometry(800, 480, stableInsets = insets)).railSide,
        )
    }

    @Test
    fun theContentInsetsDontMoveTheRail() {
        val insets = ScreenInsets(130, 0, 130, 0)
        val layout = systemUiLayout(geometry(800, 480, contentInsets = insets))
        assertEquals(RailSide.Left, layout.railSide)
        assertEquals(ScreenInsets(RAIL_THICKNESS_DP, 0, 0, 0), layout.providedInsets)
        assertEquals(ScreenRect(130, 0, 670, 480), layout.apps)
    }

    @Test
    fun contentInsetsOverTheWholeRailLeaveItEmpty() {
        val layout =
            systemUiLayout(geometry(800, 480, contentInsets = ScreenInsets(130, 0, 130, 0)))
        assertEquals(ScreenRect(130, 0, 130, 480), layout.rail)
    }

    @Test
    fun aCutoutOnTheLeftKeepsItsWholeColumnOutOfTheApps() {
        val layout =
            systemUiLayout(geometry(1280, 720, cutouts = listOf(ScreenRect(0, 100, 300, 200))))
        assertEquals(ScreenRect(300, 0, 300 + RAIL_THICKNESS_DP, 720), layout.rail)
        assertEquals(ScreenRect(300 + RAIL_THICKNESS_DP, 0, 1280, 720), layout.apps)
    }

    @Test
    fun aCutoutAwayFromTheLeftEdgeTakesItsWidthFromTheRight() {
        val layout =
            systemUiLayout(geometry(1280, 720, cutouts = listOf(ScreenRect(900, 100, 1100, 300))))
        assertEquals(ScreenRect(RAIL_THICKNESS_DP, 0, 1080, 720), layout.apps)
    }

    @Test
    fun onlyTheFirstCutoutIsKeptOut() {
        val layout =
            systemUiLayout(
                geometry(
                    1280,
                    720,
                    cutouts = listOf(ScreenRect(900, 0, 1100, 100), ScreenRect(0, 0, 300, 100)),
                )
            )
        assertEquals(ScreenRect(RAIL_THICKNESS_DP, 0, 1080, 720), layout.apps)
    }

    @Test
    fun aCutoutAsWideAsTheScreenIsIgnored() {
        val layout =
            systemUiLayout(geometry(800, 480, cutouts = listOf(ScreenRect(0, 0, 800, 100))))
        assertEquals(ScreenRect(RAIL_THICKNESS_DP, 0, 800, 480), layout.apps)
    }

    @Test
    fun theRailSideCountsTheCutout() {
        val layout =
            systemUiLayout(geometry(800, 480, cutouts = listOf(ScreenRect(0, 0, 300, 100))))
        assertEquals(RailSide.Bottom, layout.railSide)
        assertEquals(ScreenRect(300, 0, 800, 480 - RAIL_THICKNESS_DP), layout.apps)
    }

    @Test
    fun contentInsetsNarrowTheRailWithoutMovingItsEdge() {
        val layout =
            systemUiLayout(
                geometry(
                    800,
                    480,
                    stableInsets = ScreenInsets(20, 0, 0, 0),
                    contentInsets = ScreenInsets(50, 10, 0, 0),
                )
            )
        assertEquals(ScreenRect(50, 10, 20 + RAIL_THICKNESS_DP, 480), layout.rail)
        assertEquals(ScreenRect(20 + RAIL_THICKNESS_DP, 10, 800, 480), layout.apps)
    }

    @Test
    fun contentInsetsReachingPastTheRailShrinkTheApps() {
        val layout =
            systemUiLayout(
                geometry(
                    800,
                    480,
                    contentInsets = ScreenInsets(100, 0, 0, 0),
                )
            )
        assertEquals(ScreenRect(100, 0, 800, 480), layout.apps)
    }

    @Test
    fun theRailProvidesItsStripAsInsets() {
        assertEquals(
            ScreenInsets(30 + RAIL_THICKNESS_DP, 0, 0, 0),
            systemUiLayout(geometry(800, 480, stableInsets = ScreenInsets(30, 0, 0, 0)))
                .providedInsets,
        )
        assertEquals(
            ScreenInsets(0, 0, RAIL_THICKNESS_DP, 0),
            systemUiLayout(geometry(800, 480, isDriverOnRight = true)).providedInsets,
        )
        assertEquals(
            ScreenInsets(0, 0, 0, RAIL_THICKNESS_DP),
            systemUiLayout(geometry(720, 1280)).providedInsets,
        )
    }
}
