package io.github.octoclonius.libreauto.projection.display

import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.NO_INSETS
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.protocol.media.CarInsets
import io.github.octoclonius.libreauto.protocol.media.CarRect
import io.github.octoclonius.libreauto.protocol.media.VideoFormat
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class CarLayoutTest {

    private val format = VideoFormat(800, 480, 30, 160)
    private val geometry = carGeometry(format, isDriverOnRight = false)

    @Test
    fun theGeometryIsTheCarsScreenInDisplayCoordinates() {
        assertEquals(
            CarGeometry(
                800,
                480,
                160,
                true,
                NO_INSETS,
                NO_INSETS,
                emptyList(),
            ),
            carGeometry(format, isDriverOnRight = true),
        )
    }

    @Test
    fun wideCarPixelsStretchTheGeometrysInsetsAndCutouts() {
        val wide =
            VideoFormat(
                800,
                480,
                30,
                160,
                contentInsets = CarInsets(top = 10, bottom = 0, left = 30, right = 0),
                pixelAspectRatioE4 = 20000,
                cutouts = listOf(CarRect(0, 100, 50, 200)),
            )
        val stretched = carGeometry(wide, isDriverOnRight = false)
        assertEquals(1600, stretched.width)
        assertEquals(
            ScreenInsets(60, 10, 0, 0),
            stretched.contentInsets,
        )
        assertEquals(listOf(ScreenRect(0, 100, 100, 200)), stretched.cutouts)
    }

    @Test
    fun insetsLeavingNoContentAreaAreLeftOut() {
        val unusable =
            VideoFormat(
                800,
                480,
                30,
                160,
                contentInsets = CarInsets(top = 0, bottom = 0, left = 500, right = 400),
            )
        assertEquals(
            NO_INSETS,
            carGeometry(unusable, isDriverOnRight = false).contentInsets,
        )
    }

    @Test
    fun anAppsAreaInsideTheScreenIsAccepted() {
        assertNull(layoutError(geometry, ScreenRect(80, 0, 800, 480)))
        assertNull(layoutError(geometry, ScreenRect(0, 0, 800, 480)))
    }

    @Test
    fun anEmptyAppsAreaIsRefused() {
        assertNotNull(layoutError(geometry, ScreenRect(80, 0, 80, 480)))
        assertNotNull(layoutError(geometry, ScreenRect(80, 300, 800, 200)))
    }

    @Test
    fun anAppsAreaReachingOutsideTheScreenIsRefused() {
        assertNotNull(layoutError(geometry, ScreenRect(-1, 0, 800, 480)))
        assertNotNull(layoutError(geometry, ScreenRect(80, 0, 801, 480)))
        assertNotNull(layoutError(geometry, ScreenRect(80, 0, 800, 481)))
    }

    @Test
    fun theLayoutPlacesTheAppsWhereTheSystemUiSaid() {
        val layout = carLayout(format, geometry, ScreenRect(80, 0, 800, 480))
        assertEquals(Area(0, 0, 800, 480), layout.display)
        assertEquals(Area(80, 0, 800, 480), layout.apps)
    }

    @Test
    fun theAppsDensityMakesTheAppsAreaTabletSized() {
        assertEquals(128, carLayout(format, geometry, ScreenRect(80, 0, 800, 480)).appsDensity)
    }

    @Test
    fun theAppsDensityRoundsDown() {
        assertEquals(127, carLayout(format, geometry, ScreenRect(80, 0, 800, 479)).appsDensity)
    }

    @Test
    fun theAppsDensityFollowsTheShorterSideOfTheAppsArea() {
        val portrait = VideoFormat(720, 1280, 30, 240)
        val layout =
            carLayout(
                portrait,
                carGeometry(portrait, isDriverOnRight = false),
                ScreenRect(0, 0, 720, 1160),
            )
        assertEquals(192, layout.appsDensity)
    }

    @Test
    fun aTabletSizedCarKeepsItsDensity() {
        val large = VideoFormat(1920, 1080, 30, 160)
        val layout =
            carLayout(
                large,
                carGeometry(large, isDriverOnRight = false),
                ScreenRect(80, 0, 1920, 1080),
            )
        assertEquals(160, layout.appsDensity)
    }

    @Test
    fun theAppsDensityStaysAtItsCeilingWhenTheAppsAreaAllowsMore() {
        val layout = carLayout(format, geometry, ScreenRect(80, 0, 800, 480), maxAppsDensity = 100)
        assertEquals(100, layout.appsDensity)
    }

    @Test
    fun theAppsDensityDropsBelowItsCeilingToKeepTheTabletLayout() {
        val layout = carLayout(format, geometry, ScreenRect(80, 40, 800, 480), maxAppsDensity = 128)
        assertEquals(440 * 160 / 600, layout.appsDensity)
    }
}
