package io.github.octoclonius.libreauto.systemui

import android.util.DisplayMetrics
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.car.api.appsArea
import io.github.octoclonius.libreauto.car.api.cutoutInsets
import io.github.octoclonius.libreauto.car.api.inset
import io.github.octoclonius.libreauto.car.api.safeInsets
import io.github.octoclonius.libreauto.car.api.union
import kotlin.math.roundToInt

internal const val RAIL_THICKNESS_DP = 80

enum class RailSide {
    Left,
    Right,
    Bottom,
}

internal data class SystemUiLayout(
    val isDriverOnRight: Boolean,
    val railSide: RailSide,
    val rail: ScreenRect,
    val providedInsets: ScreenInsets,
    val apps: ScreenRect,
)

internal fun systemUiLayout(geometry: CarGeometry): SystemUiLayout {
    val width = geometry.width
    val height = geometry.height
    val permanent = geometry.stableInsets.union(geometry.cutoutInsets)
    val thickness =
        (RAIL_THICKNESS_DP.toDouble() * geometry.densityDpi / DisplayMetrics.DENSITY_DEFAULT)
            .roundToInt()
    val side =
        railSide(
            width - permanent.left - permanent.right,
            height - permanent.top - permanent.bottom,
            thickness,
            geometry.isDriverOnRight,
        )
    val (strip, providedInsets) =
        when (side) {
            RailSide.Left -> {
                val edge = permanent.left + thickness
                ScreenRect(0, 0, edge, height) to ScreenInsets(edge, 0, 0, 0)
            }
            RailSide.Right -> {
                val edge = width - permanent.right - thickness
                ScreenRect(edge, 0, width, height) to ScreenInsets(0, 0, width - edge, 0)
            }
            RailSide.Bottom -> {
                val edge = height - permanent.bottom - thickness
                ScreenRect(0, edge, width, height) to ScreenInsets(0, 0, 0, height - edge)
            }
        }
    return SystemUiLayout(
        geometry.isDriverOnRight,
        side,
        strip.intersect(ScreenRect(0, 0, width, height).inset(geometry.safeInsets)),
        providedInsets,
        geometry.appsArea(providedInsets),
    )
}

private fun ScreenRect.intersect(other: ScreenRect): ScreenRect {
    val left = maxOf(left, other.left)
    val top = maxOf(top, other.top)
    return ScreenRect(
        left,
        top,
        minOf(right, other.right).coerceAtLeast(left),
        minOf(bottom, other.bottom).coerceAtLeast(top),
    )
}

private fun railSide(width: Int, height: Int, thickness: Int, isDriverOnRight: Boolean): RailSide =
    when {
        width - thickness <= height -> RailSide.Bottom
        isDriverOnRight -> RailSide.Right
        else -> RailSide.Left
    }
