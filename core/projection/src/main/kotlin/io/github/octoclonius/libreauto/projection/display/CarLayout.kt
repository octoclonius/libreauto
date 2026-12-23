package io.github.octoclonius.libreauto.projection.display

import android.util.DisplayMetrics
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.protocol.media.CarInsets
import io.github.octoclonius.libreauto.protocol.media.VideoFormat

private const val TABLET_SMALLEST_WIDTH_DP = 600

internal data class Area(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width: Int
        get() = right - left

    val height: Int
        get() = bottom - top

    fun contains(x: Int, y: Int): Boolean = x in left until right && y in top until bottom

    fun toScreenRect(): ScreenRect = ScreenRect(left, top, right, bottom)
}

internal data class CarLayout(
    val format: VideoFormat,
    val geometry: CarGeometry,
    val systemUi: Area,
    val apps: Area,
    val appsDensity: Int,
)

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
): CarLayout {
    val appsArea = Area(apps.left, apps.top, apps.right, apps.bottom)
    return CarLayout(
        format,
        geometry,
        Area(0, 0, format.frameDisplayWidth, format.frameDisplayHeight),
        appsArea,
        appsDensity =
            if (forcesTabletLayout) minOf(maxAppsDensity, maxTabletDensity(appsArea))
            else maxAppsDensity,
    )
}

private fun maxTabletDensity(area: Area): Int =
    minOf(area.width, area.height) * DisplayMetrics.DENSITY_DEFAULT / TABLET_SMALLEST_WIDTH_DP

internal fun maxAppsDensity(previous: CarLayout, format: VideoFormat): Int =
    if (format.margins == previous.format.margins) previous.appsDensity else format.density

private fun CarInsets.toScreenInsets(): ScreenInsets = ScreenInsets(left, top, right, bottom)
