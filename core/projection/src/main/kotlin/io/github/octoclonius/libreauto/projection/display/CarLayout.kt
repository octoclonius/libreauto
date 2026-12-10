package io.github.octoclonius.libreauto.projection.display

import android.util.DisplayMetrics
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.car.api.height
import io.github.octoclonius.libreauto.car.api.width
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
    val display: Area,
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

internal fun layoutError(geometry: CarGeometry, apps: ScreenRect): String? =
    when {
        apps.width <= 0 || apps.height <= 0 -> "The apps area $apps is empty"
        apps.left < 0 ||
            apps.top < 0 ||
            apps.right > geometry.width ||
            apps.bottom > geometry.height ->
            "The apps area $apps isn't inside the ${geometry.width}x${geometry.height} screen"
        else -> null
    }

internal fun carLayout(
    format: VideoFormat,
    geometry: CarGeometry,
    apps: ScreenRect,
    maxAppsDensity: Int = format.density,
): CarLayout {
    val appsArea = Area(apps.left, apps.top, apps.right, apps.bottom)
    return CarLayout(
        format,
        geometry,
        Area(0, 0, geometry.width, geometry.height),
        appsArea,
        appsDensity =
            minOf(
                maxAppsDensity,
                minOf(appsArea.width, appsArea.height) * DisplayMetrics.DENSITY_DEFAULT /
                    TABLET_SMALLEST_WIDTH_DP,
            ),
    )
}

private fun CarInsets.toScreenInsets(): ScreenInsets = ScreenInsets(left, top, right, bottom)
