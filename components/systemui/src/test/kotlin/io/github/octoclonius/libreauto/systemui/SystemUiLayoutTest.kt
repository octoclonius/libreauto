package io.github.octoclonius.libreauto.systemui

import android.graphics.Insets
import android.graphics.Rect
import io.github.octoclonius.libreauto.car.component.CarGeometry
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SystemUiLayoutTest {

    private val apps = Rect(1, 2, 3, 4)

    private fun geometry(
        width: Int,
        height: Int,
        densityDpi: Int = 160,
        stableInsets: Insets = Insets.NONE,
        safeInsets: Insets = stableInsets,
    ) =
        CarGeometry(
            width,
            height,
            densityDpi,
            stableInsets,
            safeInsets,
            hasClock = false,
            hasBatteryLevel = false,
            hasPhoneSignal = false,
            hasNativeUiAffordance = false,
        )

    private fun layout(geometry: CarGeometry, isDriverOnRight: Boolean = false) =
        systemUiLayout(geometry, apps, isDriverOnRight)

    @Test
    fun theAppsAreWhereLibreAutoPutThem() {
        assertEquals(apps, layout(geometry(800, 480)).apps)
    }

    @Test
    fun aWideScreenHasTheRailOnTheLeftForALeftHandDriveCar() {
        val layout = layout(geometry(800, 480))
        assertEquals(RailSide.Left, layout.railSide)
        assertEquals(Rect(0, 0, RAIL_THICKNESS_DP, 480), layout.rail)
    }

    @Test
    fun aWideScreenHasTheRailOnTheRightForARightHandDriveCar() {
        val layout = layout(geometry(800, 480), isDriverOnRight = true)
        assertEquals(RailSide.Right, layout.railSide)
        assertEquals(Rect(800 - RAIL_THICKNESS_DP, 0, 800, 480), layout.rail)
    }

    @Test
    fun aPortraitScreenHasTheRailAtTheBottom() {
        val layout = layout(geometry(720, 1280))
        assertEquals(RailSide.Bottom, layout.railSide)
        assertEquals(Rect(0, 1280 - RAIL_THICKNESS_DP, 720, 1280), layout.rail)
    }

    @Test
    fun theRailGoesToTheBottomWhenTheRestWouldBeSquare() {
        assertEquals(RailSide.Bottom, layout(geometry(480 + RAIL_THICKNESS_DP, 480)).railSide)
        assertEquals(RailSide.Left, layout(geometry(480 + RAIL_THICKNESS_DP + 1, 480)).railSide)
    }

    @Test
    fun theRailIsThickerOnADenserScreen() {
        val layout = layout(geometry(1920, 1080, densityDpi = 320))
        assertEquals(Rect(0, 0, RAIL_THICKNESS_DP * 2, 1080), layout.rail)
    }

    @Test
    fun theRailStaysInsideTheInsets() {
        val layout = layout(geometry(800, 480, stableInsets = Insets.of(30, 10, 40, 20)))
        assertEquals(Rect(30, 10, 30 + RAIL_THICKNESS_DP, 460), layout.rail)
    }

    @Test
    fun aRailOnTheRightStaysInsideTheInsets() {
        val insets = Insets.of(30, 10, 40, 20)
        val layout = layout(geometry(800, 480, stableInsets = insets), isDriverOnRight = true)
        assertEquals(Rect(760 - RAIL_THICKNESS_DP, 10, 760, 460), layout.rail)
    }

    @Test
    fun aRailAtTheBottomStaysInsideTheInsets() {
        val layout = layout(geometry(720, 1280, stableInsets = Insets.of(30, 10, 40, 20)))
        assertEquals(Rect(30, 1260 - RAIL_THICKNESS_DP, 680, 1260), layout.rail)
    }

    @Test
    fun theRailSideFollowsTheStableInsets() {
        val insets = Insets.of(130, 0, 130, 0)
        assertEquals(RailSide.Bottom, layout(geometry(800, 480, stableInsets = insets)).railSide)
    }

    @Test
    fun theSafeInsetsDontMoveTheRail() {
        val geometry = geometry(800, 480, safeInsets = Insets.of(130, 0, 130, 0))
        assertEquals(RailSide.Left, layout(geometry).railSide)
        assertEquals(
            Insets.of(RAIL_THICKNESS_DP, 0, 0, 0),
            providedInsets(geometry, isDriverOnRight = false),
        )
    }

    @Test
    fun safeInsetsOverTheWholeRailLeaveItEmpty() {
        val layout = layout(geometry(800, 480, safeInsets = Insets.of(130, 0, 130, 0)))
        assertEquals(Rect(130, 0, 130, 480), layout.rail)
    }

    @Test
    fun safeInsetsNarrowTheRailWithoutMovingItsEdge() {
        val layout =
            layout(
                geometry(
                    800,
                    480,
                    stableInsets = Insets.of(20, 0, 0, 0),
                    safeInsets = Insets.of(50, 10, 0, 0),
                )
            )
        assertEquals(Rect(50, 10, 20 + RAIL_THICKNESS_DP, 480), layout.rail)
    }

    @Test
    fun theRailProvidesItsStripAsInsets() {
        assertEquals(
            Insets.of(30 + RAIL_THICKNESS_DP, 0, 0, 0),
            providedInsets(
                geometry(800, 480, stableInsets = Insets.of(30, 0, 0, 0)),
                isDriverOnRight = false,
            ),
        )
        assertEquals(
            Insets.of(0, 0, RAIL_THICKNESS_DP, 0),
            providedInsets(geometry(800, 480), isDriverOnRight = true),
        )
        assertEquals(
            Insets.of(0, 0, 0, RAIL_THICKNESS_DP),
            providedInsets(geometry(720, 1280), isDriverOnRight = false),
        )
    }
}
