package io.github.octoclonius.libreauto.projection.display

import android.content.res.Configuration
import android.util.DisplayMetrics
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.privileged.api.DisplaySize
import io.github.octoclonius.libreauto.protocol.control.UiElement
import io.github.octoclonius.libreauto.protocol.media.CarInsets
import io.github.octoclonius.libreauto.protocol.media.VideoFormat

private const val TABLET_SMALLEST_WIDTH_DP = 600

internal data class AppsLayout(val providedInsets: ScreenInsets, val densityDpi: Int)

internal data class CarLayout(
    val format: VideoFormat,
    val geometry: CarGeometry,
    val systemUi: ScreenRect,
    val apps: ScreenRect,
    val appsDensity: Int,
) {
    val appsSize: DisplaySize
        get() = DisplaySize(apps.width, apps.height, appsDensity)
}

internal fun carGeometry(
    format: VideoFormat,
    isDriverOnRight: Boolean,
    uiElements: Set<Int>,
): CarGeometry {
    val stableInsets = format.displayStableInsets.toScreenInsets().union(cutoutInsets(format))
    return CarGeometry(
        format.displayWidth,
        format.displayHeight,
        format.density,
        isDriverOnRight,
        stableInsets,
        stableInsets.union(format.displayContentInsets.toScreenInsets()),
        UiElement.CLOCK in uiElements,
        UiElement.BATTERY_LEVEL in uiElements,
        UiElement.PHONE_SIGNAL in uiElements,
        UiElement.NATIVE_UI_AFFORDANCE in uiElements,
    )
}

internal fun cutoutInsets(format: VideoFormat): ScreenInsets {
    val cutout = format.cutouts.firstOrNull() ?: return NO_INSETS
    val left = format.displayX(cutout.left)
    val width = format.displayX(cutout.right) - left
    return when {
        width <= 0 || width >= format.displayWidth -> NO_INSETS
        left == 0 -> ScreenInsets(width, 0, 0, 0)
        else -> ScreenInsets(0, 0, width, 0)
    }
}

internal fun CarGeometry.appsArea(providedInsets: ScreenInsets): ScreenRect =
    screen.inset(safeInsets.union(providedInsets))

internal fun carLayout(
    format: VideoFormat,
    geometry: CarGeometry,
    apps: ScreenRect,
    requestedAppsDensity: Int,
    maxAppsDensity: Int,
): CarLayout =
    CarLayout(
        format,
        geometry,
        ScreenRect(0, 0, format.frameDisplayWidth, format.frameDisplayHeight),
        apps,
        appsDensity =
            if (requestedAppsDensity != Configuration.DENSITY_DPI_UNDEFINED) requestedAppsDensity
            else minOf(maxAppsDensity, maxTabletDensity(apps)),
    )

private fun maxTabletDensity(area: ScreenRect): Int =
    minOf(area.width, area.height) * DisplayMetrics.DENSITY_DEFAULT / TABLET_SMALLEST_WIDTH_DP

internal fun maxAppsDensity(previous: CarLayout, format: VideoFormat): Int =
    if (format.margins == previous.format.margins) previous.appsDensity else format.density

private fun CarInsets.toScreenInsets(): ScreenInsets = ScreenInsets(left, top, right, bottom)
