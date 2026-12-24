package io.github.octoclonius.libreauto.projection.display

import android.util.DisplayMetrics
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.car.api.height
import io.github.octoclonius.libreauto.car.api.width
import io.github.octoclonius.libreauto.privileged.api.DisplaySize
import io.github.octoclonius.libreauto.protocol.media.CarInsets
import io.github.octoclonius.libreauto.protocol.media.VideoFormat

private const val TABLET_SMALLEST_WIDTH_DP = 600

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

internal fun carGeometry(format: VideoFormat, isDriverOnRight: Boolean): CarGeometry =
    CarGeometry(
        format.displayWidth,
        format.displayHeight,
        format.density,
        isDriverOnRight,
        format.displayStableInsets.toScreenInsets(),
        format.displayContentInsets.toScreenInsets(),
        format.cutouts.map {
            ScreenRect(
                format.displayX(it.left),
                format.displayY(it.top),
                format.displayX(it.right),
                format.displayY(it.bottom),
            )
        },
    )

internal fun carLayout(
    format: VideoFormat,
    geometry: CarGeometry,
    apps: ScreenRect,
    maxAppsDensity: Int = format.density,
    forcesTabletLayout: Boolean = true,
): CarLayout =
    CarLayout(
        format,
        geometry,
        ScreenRect(0, 0, format.frameDisplayWidth, format.frameDisplayHeight),
        apps,
        appsDensity =
            if (forcesTabletLayout) minOf(maxAppsDensity, maxTabletDensity(apps))
            else maxAppsDensity,
    )

private fun maxTabletDensity(area: ScreenRect): Int =
    minOf(area.width, area.height) * DisplayMetrics.DENSITY_DEFAULT / TABLET_SMALLEST_WIDTH_DP

internal fun maxAppsDensity(previous: CarLayout, format: VideoFormat): Int =
    if (format.margins == previous.format.margins) previous.appsDensity else format.density

private fun CarInsets.toScreenInsets(): ScreenInsets = ScreenInsets(left, top, right, bottom)
