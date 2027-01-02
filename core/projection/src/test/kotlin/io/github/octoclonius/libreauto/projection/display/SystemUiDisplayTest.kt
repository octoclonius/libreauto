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
    private val rail = ScreenInsets(80, 0, 0, 0)

    private fun geometry(safeInsets: ScreenInsets): CarGeometry =
        CarGeometry(800, 480, 160, false, NO_INSETS, safeInsets, false, false, false, false)

    @Test
    fun theAnswerToTheLatestRequestIsUsed() {
        assertNull(display.getProvidedInsets(fullScreen))
        display.setProvidedInsets(requestId(), rail)
        assertEquals(rail, display.getProvidedInsets(fullScreen))
    }

    @Test
    fun aLateAnswerToAnEarlierRequestIsNotUsed() {
        display.getProvidedInsets(fullScreen)
        val earlier = requestId()
        display.getProvidedInsets(belowACarBar)
        display.setProvidedInsets(earlier, rail)
        assertNull(display.getProvidedInsets(belowACarBar))
    }

    @Test
    fun anEarlierGeometryIsRequestedAgain() {
        display.getProvidedInsets(fullScreen)
        display.setProvidedInsets(requestId(), rail)
        display.getProvidedInsets(belowACarBar)
        assertNull(display.getProvidedInsets(fullScreen))
        display.setProvidedInsets(requestId(), rail)
        assertEquals(rail, display.getProvidedInsets(fullScreen))
    }

    private fun requestId(): Int = checkNotNull(display.insetsRequest.value).id
}
