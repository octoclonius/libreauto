package io.github.octoclonius.libreauto.systemui.overlay

import androidx.compose.ui.geometry.Rect
import io.github.octoclonius.libreauto.car.api.ScreenRect
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PopUpsTest {

    @Test
    fun withoutAPopUpNothingTakesTouches() {
        assertNull(touchArea(null, null))
    }

    @Test
    fun partsOfAPixelAreIncluded() {
        assertEquals(
            ScreenRect(10, 20, 101, 61),
            touchArea(Rect(10.6f, 20.2f, 100.1f, 60.9f), null),
        )
    }

    @Test
    fun twoPopUpsShareOneArea() {
        assertEquals(
            ScreenRect(10, 0, 220, 90),
            touchArea(Rect(20f, 40f, 220f, 90f), Rect(10f, 0f, 200f, 30f)),
        )
    }
}
