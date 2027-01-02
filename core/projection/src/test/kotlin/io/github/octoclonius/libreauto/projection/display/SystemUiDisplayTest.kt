package io.github.octoclonius.libreauto.projection.display

import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class SystemUiDisplayTest {

    private val display = SystemUiDisplay()
    private val fullScreen = geometry(NO_INSETS)
    private val belowACarBar = geometry(ScreenInsets(0, 40, 0, 0))
    private val rail = AppsLayout(ScreenInsets(80, 0, 0, 0), 160)

    private fun geometry(safeInsets: ScreenInsets): CarGeometry =
        CarGeometry(800, 480, 160, false, NO_INSETS, safeInsets, false, false, false, false)

    @Test
    fun theAnswerToTheLatestRequestIsUsed() {
        assertNull(display.getAppsLayout(fullScreen))
        display.setAppsLayout(requestId(), rail)
        assertEquals(rail, display.getAppsLayout(fullScreen))
    }

    @Test
    fun aLateAnswerToAnEarlierRequestIsNotUsed() {
        display.getAppsLayout(fullScreen)
        val earlier = requestId()
        display.getAppsLayout(belowACarBar)
        display.setAppsLayout(earlier, rail)
        assertNull(display.getAppsLayout(belowACarBar))
    }

    @Test
    fun anEarlierGeometryIsRequestedAgain() {
        display.getAppsLayout(fullScreen)
        display.setAppsLayout(requestId(), rail)
        display.getAppsLayout(belowACarBar)
        assertNull(display.getAppsLayout(fullScreen))
        display.setAppsLayout(requestId(), rail)
        assertEquals(rail, display.getAppsLayout(fullScreen))
    }

    private fun requestId(): Int = checkNotNull(display.appsLayoutRequest.value).id
}
