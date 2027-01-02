package io.github.octoclonius.libreauto.projection.display

import android.content.res.Configuration
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.protocol.media.CarInsets
import io.github.octoclonius.libreauto.protocol.media.CarRect
import io.github.octoclonius.libreauto.protocol.media.VideoFormat
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CarLayoutTest {

    private val format = VideoFormat(800, 480, 30, 160)
    private val geometry = geometry(format)

    private fun geometry(format: VideoFormat): CarGeometry =
        carGeometry(format, isDriverOnRight = false, uiElements = emptySet())

    private fun layout(
        format: VideoFormat,
        geometry: CarGeometry,
        apps: ScreenRect,
        requestedAppsDensity: Int = Configuration.DENSITY_DPI_UNDEFINED,
        maxAppsDensity: Int = format.density,
    ): CarLayout = carLayout(format, geometry, apps, requestedAppsDensity, maxAppsDensity)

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
                false,
                false,
                false,
                false,
            ),
            carGeometry(format, isDriverOnRight = true, uiElements = emptySet()),
        )
    }

    @Test
    fun theGeometrySaysWhatTheCarShowsItself() {
        for (element in 1..4) {
            val geometry = carGeometry(format, isDriverOnRight = false, uiElements = setOf(element))
            assertEquals(element == 1, geometry.hasClock)
            assertEquals(element == 2, geometry.hasBatteryLevel)
            assertEquals(element == 3, geometry.hasPhoneSignal)
            assertEquals(element == 4, geometry.hasNativeUiAffordance)
        }
    }

    @Test
    fun wideCarPixelsStretchTheGeometrysInsets() {
        val wide =
            VideoFormat(
                800,
                480,
                30,
                160,
                contentInsets = CarInsets(top = 10, bottom = 0, left = 30, right = 0),
                pixelAspectRatioE4 = 20000,
            )
        val stretched = geometry(wide)
        assertEquals(1600, stretched.width)
        assertEquals(
            ScreenInsets(60, 10, 0, 0),
            stretched.safeInsets,
        )
    }

    @Test
    fun aCutoutAtTheLeftEdgeIsAColumnOnTheLeft() {
        val format = VideoFormat(1280, 720, 30, 160, cutouts = listOf(CarRect(0, 100, 300, 200)))
        assertEquals(
            ScreenInsets(300, 0, 0, 0),
            geometry(format).stableInsets,
        )
    }

    @Test
    fun anyOtherCutoutIsAColumnOfItsWidthOnTheRight() {
        val format = VideoFormat(1280, 720, 30, 160, cutouts = listOf(CarRect(500, 300, 700, 400)))
        assertEquals(
            ScreenInsets(0, 0, 200, 0),
            geometry(format).stableInsets,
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
            geometry(format).stableInsets,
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
            geometry(format).stableInsets,
        )
    }

    @Test
    fun aCutoutAsWideAsTheDisplayOrEmptyMakesNoColumn() {
        for (cutout in listOf(CarRect(0, 0, 1280, 100), CarRect(300, 0, 300, 100))) {
            assertEquals(
                NO_INSETS,
                geometry(VideoFormat(1280, 720, 30, 160, cutouts = listOf(cutout))).stableInsets,
            )
        }
    }

    @Test
    fun theSafeInsetsCoverTheStableInsetsTheCutoutAndTheContentInsets() {
        val format =
            VideoFormat(
                1280,
                720,
                30,
                160,
                contentInsets = CarInsets(top = 40, bottom = 0, left = 0, right = 10),
                stableInsets = CarInsets(top = 0, bottom = 20, left = 0, right = 10),
                cutouts = listOf(CarRect(0, 100, 300, 200)),
            )
        val geometry = geometry(format)
        assertEquals(ScreenInsets(300, 0, 10, 20), geometry.stableInsets)
        assertEquals(ScreenInsets(300, 40, 10, 20), geometry.safeInsets)
    }

    @Test
    fun theAppsAreaLeavesOutTheSafeAndTheProvidedInsets() {
        val insets = ScreenInsets(100, 10, 0, 0)
        val geometry =
            CarGeometry(800, 480, 160, false, NO_INSETS, insets, false, false, false, false)
        assertEquals(ScreenRect(100, 10, 800, 480), geometry.appsArea(ScreenInsets(80, 0, 0, 0)))
        assertEquals(ScreenRect(120, 10, 800, 480), geometry.appsArea(ScreenInsets(120, 0, 0, 0)))
        assertEquals(ScreenRect(100, 10, 800, 400), geometry.appsArea(ScreenInsets(0, 0, 0, 80)))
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
            layout(
                tahoe,
                geometry(tahoe),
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
            geometry(unusable).safeInsets,
        )
    }

    @Test
    fun theLayoutPlacesTheAppsWhereTheSystemUiSaid() {
        val layout = layout(format, geometry, ScreenRect(80, 0, 800, 480))
        assertEquals(ScreenRect(0, 0, 800, 480), layout.systemUi)
        assertEquals(ScreenRect(80, 0, 800, 480), layout.apps)
    }

    @Test
    fun newInsetsKeepTheLoweredAppsDensity() {
        val lowered = layout(format, geometry, ScreenRect(80, 100, 800, 480))
        val newInsets = format.copy(contentInsets = CarInsets(top = 0, bottom = 20, 0, 0))
        assertEquals(101, maxAppsDensity(lowered, newInsets))
    }

    @Test
    fun newMarginsStartFromTheCarsDensityAgain() {
        val lowered = layout(format, geometry, ScreenRect(80, 100, 800, 480))
        val newMargins = format.copy(margins = CarInsets(top = 0, bottom = 0, left = 0, right = 40))
        assertEquals(160, maxAppsDensity(lowered, newMargins))
    }

    @Test
    fun theAppsDensityMakesTheAppsAreaTabletSized() {
        assertEquals(128, layout(format, geometry, ScreenRect(80, 0, 800, 480)).appsDensity)
    }

    @Test
    fun theAppsDensityRoundsDown() {
        assertEquals(127, layout(format, geometry, ScreenRect(80, 0, 800, 479)).appsDensity)
    }

    @Test
    fun theAppsDensityFollowsTheShorterSideOfTheAppsArea() {
        val portrait = VideoFormat(720, 1280, 30, 240)
        val layout =
            layout(
                portrait,
                geometry(portrait),
                ScreenRect(0, 0, 720, 1160),
            )
        assertEquals(192, layout.appsDensity)
    }

    @Test
    fun aTabletSizedCarKeepsItsDensity() {
        val large = VideoFormat(1920, 1080, 30, 160)
        val layout =
            layout(
                large,
                geometry(large),
                ScreenRect(80, 0, 1920, 1080),
            )
        assertEquals(160, layout.appsDensity)
    }

    @Test
    fun theAppsDensityStaysAtItsCeilingWhenTheAppsAreaAllowsMore() {
        val layout = layout(format, geometry, ScreenRect(80, 0, 800, 480), maxAppsDensity = 100)
        assertEquals(100, layout.appsDensity)
    }

    @Test
    fun theAppsDensityDropsBelowItsCeilingToKeepTheTabletLayout() {
        val layout = layout(format, geometry, ScreenRect(80, 40, 800, 480), maxAppsDensity = 128)
        assertEquals(440 * 160 / 600, layout.appsDensity)
    }

    @Test
    fun aRequestedAppsDensityReplacesTheTabletLayout() {
        val apps = ScreenRect(80, 0, 800, 480)
        assertEquals(160, layout(format, geometry, apps, requestedAppsDensity = 160).appsDensity)
        assertEquals(200, layout(format, geometry, apps, requestedAppsDensity = 200).appsDensity)
    }

    @Test
    fun aRequestedAppsDensityIsNotLimitedByTheOneBefore() {
        val layout =
            layout(
                format,
                geometry,
                ScreenRect(80, 0, 800, 480),
                requestedAppsDensity = 160,
                maxAppsDensity = 128,
            )
        assertEquals(160, layout.appsDensity)
    }

    @Test
    fun aClusterKeepsTheCarsDensity() {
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
        val clusterGeometry = geometry(cluster)
        val layout =
            layout(
                cluster,
                clusterGeometry,
                clusterGeometry.appsArea(NO_INSETS),
                requestedAppsDensity = clusterGeometry.densityDpi,
            )
        assertEquals(ScreenRect(524, 100, 1276, 604), layout.apps)
        assertEquals(201, layout.appsDensity)
    }
}
