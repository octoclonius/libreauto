package io.github.octoclonius.libreauto.projection.input

import android.content.res.Configuration
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.privileged.api.Touch
import io.github.octoclonius.libreauto.privileged.api.TouchPointer
import io.github.octoclonius.libreauto.projection.display.CarLayout
import io.github.octoclonius.libreauto.projection.display.carGeometry
import io.github.octoclonius.libreauto.projection.display.carLayout
import io.github.octoclonius.libreauto.projection.display.contains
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
            carGeometry(format, isDriverOnRight = false, uiElements = emptySet()),
            apps,
            Configuration.DENSITY_DPI_UNDEFINED,
            format.density,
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
    fun aGestureStartingBesideTheAppsGoesToTheSystemUiWithoutARegion() {
        val down = Touch(0, 0, listOf(TouchPointer(0, 40, 100)))
        assertEquals(
            RoutedTouch(TouchTarget.SystemUi, down),
            router.route(down, layout) { _, _ -> false },
        )
    }

    @Test
    fun aGestureStartingOverTheAppsGoesToTheSystemUiOnlyInItsRegions() {
        val down = Touch(0, 0, listOf(TouchPointer(0, 400, 100)))
        assertEquals(TouchTarget.Apps, router.route(down, layout) { _, _ -> false }?.target)
        assertEquals(TouchTarget.SystemUi, router.route(down, layout) { _, _ -> true }?.target)
    }

    @Test
    fun aGestureStartingOutsideTheScreenIsDroppedUntilItsEnd() {
        assertNull(
            router.route(Touch(0, 0, listOf(TouchPointer(0, 400, 480))), layout) { _, _ -> true }
        )
        assertNull(
            router.route(Touch(2, 0, listOf(TouchPointer(0, 400, 100))), layout) { _, _ -> true }
        )
        assertNull(
            router.route(Touch(1, 0, listOf(TouchPointer(0, 400, 100))), layout) { _, _ -> true }
        )
    }
}
