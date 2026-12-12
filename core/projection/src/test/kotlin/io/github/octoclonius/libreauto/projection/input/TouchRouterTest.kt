package io.github.octoclonius.libreauto.projection.input

import io.github.octoclonius.libreauto.projection.display.RAIL_THICKNESS_DP
import io.github.octoclonius.libreauto.projection.display.carLayout
import io.github.octoclonius.libreauto.protocol.media.CarInsets
import io.github.octoclonius.libreauto.protocol.media.VideoFormat
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class TouchRouterTest {

    private val layout = carLayout(VideoFormat(800, 480, 30, 160), isDriverOnRight = false)
    private val router = TouchRouter()

    @Test
    fun aDownWhereTheSystemUiTakesTouchesGoesToItInDisplayCoordinates() {
        assertEquals(
            RoutedTouch(TouchTarget.SystemUi, Touch(0, 0, listOf(TouchPointer(0, 40, 100)))),
            router.route(
                Touch(0, 0, listOf(TouchPointer(0, 40, 100))),
                layout,
                layout.rail::contains,
            ),
        )
    }

    @Test
    fun aDownBesideTheRailGoesToTheAppsInTheirCoordinates() {
        assertEquals(
            RoutedTouch(
                TouchTarget.Apps,
                Touch(0, 0, listOf(TouchPointer(0, 400 - RAIL_THICKNESS_DP, 100))),
            ),
            router.route(
                Touch(0, 0, listOf(TouchPointer(0, 400, 100))),
                layout,
                layout.rail::contains,
            ),
        )
    }

    @Test
    fun aGestureStaysWithWhereItStarted() {
        router.route(Touch(0, 0, listOf(TouchPointer(0, 40, 100))), layout, layout.rail::contains)
        assertEquals(
            RoutedTouch(TouchTarget.SystemUi, Touch(2, 0, listOf(TouchPointer(0, 400, 100)))),
            router.route(
                Touch(2, 0, listOf(TouchPointer(0, 400, 100))),
                layout,
                layout.rail::contains,
            ),
        )
        assertEquals(
            TouchTarget.SystemUi,
            router
                .route(
                    Touch(1, 0, listOf(TouchPointer(0, 400, 100))),
                    layout,
                    layout.rail::contains,
                )
                ?.target,
        )
    }

    @Test
    fun aSecondFingerGoesWhereTheFirstWent() {
        router.route(Touch(0, 0, listOf(TouchPointer(0, 400, 100))), layout, layout.rail::contains)
        assertEquals(
            RoutedTouch(
                TouchTarget.Apps,
                Touch(
                    5,
                    1,
                    listOf(
                        TouchPointer(0, 400 - RAIL_THICKNESS_DP, 100),
                        TouchPointer(1, 40 - RAIL_THICKNESS_DP, 100),
                    ),
                ),
            ),
            router.route(
                Touch(5, 1, listOf(TouchPointer(0, 400, 100), TouchPointer(1, 40, 100))),
                layout,
                layout.rail::contains,
            ),
        )
    }

    @Test
    fun theDownAfterAnUpChoosesAgain() {
        router.route(Touch(0, 0, listOf(TouchPointer(0, 40, 100))), layout, layout.rail::contains)
        router.route(Touch(1, 0, listOf(TouchPointer(0, 40, 100))), layout, layout.rail::contains)
        assertEquals(
            TouchTarget.Apps,
            router
                .route(
                    Touch(0, 0, listOf(TouchPointer(0, 400, 100))),
                    layout,
                    layout.rail::contains,
                )
                ?.target,
        )
    }

    @Test
    fun aDownInTheMiddleOfAGestureChoosesAgain() {
        router.route(Touch(0, 0, listOf(TouchPointer(0, 40, 100))), layout, layout.rail::contains)
        assertEquals(
            TouchTarget.Apps,
            router
                .route(
                    Touch(0, 0, listOf(TouchPointer(0, 400, 100))),
                    layout,
                    layout.rail::contains,
                )
                ?.target,
        )
    }

    @Test
    fun aMoveWithoutADownGoesWhereItIs() {
        assertEquals(
            TouchTarget.SystemUi,
            router
                .route(Touch(2, 0, listOf(TouchPointer(0, 40, 100))), layout, layout.rail::contains)
                ?.target,
        )
    }

    @Test
    fun touchesAreScaledToTheDisplayBeforeTheyAreRouted() {
        val wide = carLayout(VideoFormat(800, 480, 30, 160, pixelAspectRatioE4 = 20000), false)
        assertEquals(
            RoutedTouch(TouchTarget.SystemUi, Touch(0, 0, listOf(TouchPointer(0, 60, 100)))),
            router.route(Touch(0, 0, listOf(TouchPointer(0, 30, 100))), wide, wide.rail::contains),
        )
    }

    @Test
    fun aGestureStartingOutsideTheSystemUiAndTheAppsIsDropped() {
        val inset =
            carLayout(
                VideoFormat(
                    800,
                    480,
                    30,
                    160,
                    stableInsets = CarInsets(top = 40, bottom = 0, left = 0, right = 0),
                ),
                isDriverOnRight = false,
            )
        assertNull(
            router.route(Touch(0, 0, listOf(TouchPointer(0, 400, 10))), inset, inset.rail::contains)
        )
        assertNull(
            router.route(
                Touch(2, 0, listOf(TouchPointer(0, 400, 100))),
                inset,
                inset.rail::contains,
            )
        )
        assertNull(
            router.route(
                Touch(1, 0, listOf(TouchPointer(0, 400, 100))),
                inset,
                inset.rail::contains,
            )
        )
        assertEquals(
            TouchTarget.Apps,
            router
                .route(Touch(0, 0, listOf(TouchPointer(0, 400, 100))), inset, inset.rail::contains)
                ?.target,
        )
    }
}
