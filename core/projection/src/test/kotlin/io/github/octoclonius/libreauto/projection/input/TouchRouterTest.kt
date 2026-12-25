package io.github.octoclonius.libreauto.projection.input

import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.privileged.api.Touch
import io.github.octoclonius.libreauto.privileged.api.TouchPointer
import io.github.octoclonius.libreauto.projection.display.CarLayout
import io.github.octoclonius.libreauto.projection.display.carGeometry
import io.github.octoclonius.libreauto.projection.display.carLayout
import io.github.octoclonius.libreauto.projection.display.contains
import io.github.octoclonius.libreauto.protocol.media.CarInsets
import io.github.octoclonius.libreauto.protocol.media.VideoFormat
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class TouchRouterTest {

    companion object {
        private const val SYSTEM_UI_WIDTH = 80
    }

    private val layout =
        layout(VideoFormat(800, 480, 30, 160), ScreenRect(SYSTEM_UI_WIDTH, 0, 800, 480))
    private val systemUi = ScreenRect(0, 0, SYSTEM_UI_WIDTH, 480)
    private val router = TouchRouter()

    private fun layout(format: VideoFormat, apps: ScreenRect): CarLayout =
        carLayout(
            format,
            carGeometry(format, isDriverOnRight = false),
            apps,
            format.density,
            forcesTabletLayout = true,
        )

    @Test
    fun aDownWhereTheSystemUiTakesTouchesGoesToItInDisplayCoordinates() {
        assertEquals(
            RoutedTouch(TouchTarget.SystemUi, Touch(0, 0, listOf(TouchPointer(0, 40, 100)))),
            router.route(
                Touch(0, 0, listOf(TouchPointer(0, 40, 100))),
                layout,
                systemUi::contains,
            ),
        )
    }

    @Test
    fun aDownBesideTheSystemUiGoesToTheAppsInTheirCoordinates() {
        assertEquals(
            RoutedTouch(
                TouchTarget.Apps,
                Touch(0, 0, listOf(TouchPointer(0, 400 - SYSTEM_UI_WIDTH, 100))),
            ),
            router.route(
                Touch(0, 0, listOf(TouchPointer(0, 400, 100))),
                layout,
                systemUi::contains,
            ),
        )
    }

    @Test
    fun aGestureStaysWithWhereItStarted() {
        router.route(Touch(0, 0, listOf(TouchPointer(0, 40, 100))), layout, systemUi::contains)
        assertEquals(
            RoutedTouch(TouchTarget.SystemUi, Touch(2, 0, listOf(TouchPointer(0, 400, 100)))),
            router.route(
                Touch(2, 0, listOf(TouchPointer(0, 400, 100))),
                layout,
                systemUi::contains,
            ),
        )
        assertEquals(
            TouchTarget.SystemUi,
            router
                .route(
                    Touch(1, 0, listOf(TouchPointer(0, 400, 100))),
                    layout,
                    systemUi::contains,
                )
                ?.target,
        )
    }

    @Test
    fun aSecondFingerGoesWhereTheFirstWent() {
        router.route(Touch(0, 0, listOf(TouchPointer(0, 400, 100))), layout, systemUi::contains)
        assertEquals(
            RoutedTouch(
                TouchTarget.Apps,
                Touch(
                    5,
                    1,
                    listOf(
                        TouchPointer(0, 400 - SYSTEM_UI_WIDTH, 100),
                        TouchPointer(1, 40 - SYSTEM_UI_WIDTH, 100),
                    ),
                ),
            ),
            router.route(
                Touch(5, 1, listOf(TouchPointer(0, 400, 100), TouchPointer(1, 40, 100))),
                layout,
                systemUi::contains,
            ),
        )
    }

    @Test
    fun theDownAfterAnUpChoosesAgain() {
        router.route(Touch(0, 0, listOf(TouchPointer(0, 40, 100))), layout, systemUi::contains)
        router.route(Touch(1, 0, listOf(TouchPointer(0, 40, 100))), layout, systemUi::contains)
        assertEquals(
            TouchTarget.Apps,
            router
                .route(
                    Touch(0, 0, listOf(TouchPointer(0, 400, 100))),
                    layout,
                    systemUi::contains,
                )
                ?.target,
        )
    }

    @Test
    fun aDownInTheMiddleOfAGestureChoosesAgain() {
        router.route(Touch(0, 0, listOf(TouchPointer(0, 40, 100))), layout, systemUi::contains)
        assertEquals(
            TouchTarget.Apps,
            router
                .route(
                    Touch(0, 0, listOf(TouchPointer(0, 400, 100))),
                    layout,
                    systemUi::contains,
                )
                ?.target,
        )
    }

    @Test
    fun aMoveWithoutADownGoesWhereItIs() {
        assertEquals(
            TouchTarget.SystemUi,
            router
                .route(Touch(2, 0, listOf(TouchPointer(0, 40, 100))), layout, systemUi::contains)
                ?.target,
        )
    }

    @Test
    fun touchesAreScaledToTheDisplayBeforeTheyAreRouted() {
        val wide =
            layout(
                VideoFormat(800, 480, 30, 160, pixelAspectRatioE4 = 20000),
                ScreenRect(SYSTEM_UI_WIDTH, 0, 1600, 480),
            )
        assertEquals(
            RoutedTouch(TouchTarget.SystemUi, Touch(0, 0, listOf(TouchPointer(0, 60, 100)))),
            router.route(Touch(0, 0, listOf(TouchPointer(0, 30, 100))), wide, systemUi::contains),
        )
    }

    @Test
    fun aGestureStartingOutsideTheSystemUiAndTheAppsIsDropped() {
        val inset =
            layout(
                VideoFormat(
                    800,
                    480,
                    30,
                    160,
                    stableInsets = CarInsets(top = 40, bottom = 0, left = 0, right = 0),
                ),
                ScreenRect(SYSTEM_UI_WIDTH, 40, 800, 480),
            )
        assertNull(
            router.route(Touch(0, 0, listOf(TouchPointer(0, 400, 10))), inset, systemUi::contains)
        )
        assertNull(
            router.route(
                Touch(2, 0, listOf(TouchPointer(0, 400, 100))),
                inset,
                systemUi::contains,
            )
        )
        assertNull(
            router.route(
                Touch(1, 0, listOf(TouchPointer(0, 400, 100))),
                inset,
                systemUi::contains,
            )
        )
        assertEquals(
            TouchTarget.Apps,
            router
                .route(Touch(0, 0, listOf(TouchPointer(0, 400, 100))), inset, systemUi::contains)
                ?.target,
        )
    }
}
