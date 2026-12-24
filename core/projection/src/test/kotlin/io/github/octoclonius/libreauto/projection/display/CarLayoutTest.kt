package io.github.octoclonius.libreauto.projection.display

import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.NO_INSETS
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.car.api.appsArea
import io.github.octoclonius.libreauto.car.api.cutoutInsets
import io.github.octoclonius.libreauto.protocol.media.CarInsets
import io.github.octoclonius.libreauto.protocol.media.CarRect
import io.github.octoclonius.libreauto.protocol.media.VideoFormat
import org.junit.jupiter.api.Assertions.assertEquals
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
    fun aCutoutAtTheLeftEdgeIsAColumnOnTheLeft() {
        val format = VideoFormat(1280, 720, 30, 160, cutouts = listOf(CarRect(0, 100, 300, 200)))
        assertEquals(
            ScreenInsets(300, 0, 0, 0),
            carGeometry(format, isDriverOnRight = false).cutoutInsets,
        )
    }

    @Test
    fun anyOtherCutoutIsAColumnOfItsWidthOnTheRight() {
        val format = VideoFormat(1280, 720, 30, 160, cutouts = listOf(CarRect(500, 300, 700, 400)))
        assertEquals(
            ScreenInsets(0, 0, 200, 0),
            carGeometry(format, isDriverOnRight = false).cutoutInsets,
        )
    }

    @Test
    fun onlyTheFirstCutoutMakesAColumn() {
        val format =
            VideoFormat(
                1280,
                720,
                30,
                160,
                cutouts = listOf(CarRect(1180, 0, 1280, 100), CarRect(0, 0, 400, 100)),
            )
        assertEquals(
            ScreenInsets(0, 0, 100, 0),
            carGeometry(format, isDriverOnRight = false).cutoutInsets,
        )
    }

    @Test
    fun theCutoutColumnScalesLikeTheDisplay() {
        val format =
            VideoFormat(
                1280,
                720,
                30,
                160,
                pixelAspectRatioE4 = 15000,
                cutouts = listOf(CarRect(0, 0, 200, 100)),
            )
        assertEquals(
            ScreenInsets(300, 0, 0, 0),
            carGeometry(format, isDriverOnRight = false).cutoutInsets,
        )
    }

    @Test
    fun aCutoutAsWideAsTheDisplayOrEmptyMakesNoColumn() {
        for (cutout in listOf(CarRect(0, 0, 1280, 100), CarRect(300, 0, 300, 100))) {
            assertEquals(
                NO_INSETS,
                carGeometry(
                        VideoFormat(1280, 720, 30, 160, cutouts = listOf(cutout)),
                        isDriverOnRight = false,
                    )
                    .cutoutInsets,
            )
        }
    }

    @Test
    fun marginsShrinkTheScreenButNotTheSystemUisDisplay() {
        val tahoe =
            VideoFormat(
                1920,
                1080,
                60,
                158,
                margins = CarInsets(top = 0, bottom = 442, left = 0, right = 538),
            )
        val layout =
            carLayout(
                tahoe,
                carGeometry(tahoe, isDriverOnRight = false),
                ScreenRect(99, 19, 1184, 617),
            )
        assertEquals(1382, layout.geometry.width)
        assertEquals(638, layout.geometry.height)
        assertEquals(ScreenRect(0, 0, 1920, 1080), layout.systemUi)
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
    fun theLayoutPlacesTheAppsWhereTheSystemUiSaid() {
        val layout = carLayout(format, geometry, ScreenRect(80, 0, 800, 480))
        assertEquals(ScreenRect(0, 0, 800, 480), layout.systemUi)
        assertEquals(ScreenRect(80, 0, 800, 480), layout.apps)
    }

    @Test
    fun newInsetsKeepTheLoweredAppsDensity() {
        val lowered = carLayout(format, geometry, ScreenRect(80, 100, 800, 480))
        val newInsets = format.copy(contentInsets = CarInsets(top = 0, bottom = 20, 0, 0))
        assertEquals(101, maxAppsDensity(lowered, newInsets))
    }

    @Test
    fun newMarginsStartFromTheCarsDensityAgain() {
        val lowered = carLayout(format, geometry, ScreenRect(80, 100, 800, 480))
        val newMargins = format.copy(margins = CarInsets(top = 0, bottom = 0, left = 0, right = 40))
        assertEquals(160, maxAppsDensity(lowered, newMargins))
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

    @Test
    fun aScreenThatDoesNotForceTabletLayoutsKeepsTheCarsDensity() {
        val insets = CarInsets(top = 100, bottom = 76, left = 524, right = 530)
        val cluster =
            VideoFormat(
                1920,
                1080,
                60,
                201,
                margins = CarInsets(top = 0, bottom = 400, left = 0, right = 114),
                contentInsets = insets,
                stableInsets = insets,
            )
        val clusterGeometry = carGeometry(cluster, isDriverOnRight = false)
        val layout =
            carLayout(
                cluster,
                clusterGeometry,
                clusterGeometry.appsArea(NO_INSETS),
                forcesTabletLayout = false,
            )
        assertEquals(ScreenRect(524, 100, 1276, 604), layout.apps)
        assertEquals(201, layout.appsDensity)
    }
}
