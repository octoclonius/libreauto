package io.github.octoclonius.libreauto.systemui

import android.util.DisplayMetrics
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.car.api.inset
import kotlin.math.roundToInt

internal const val RAIL_THICKNESS_DP = 80

internal enum class RailSide {
    Left,
    Right,
    Bottom,
}

internal data class SystemUiLayout(
    val isDriverOnRight: Boolean,
    val railSide: RailSide,
    val rail: ScreenRect,
    val apps: ScreenRect,
)

private class RailPlacement(
    val side: RailSide,
    val strip: ScreenRect,
    val providedInsets: ScreenInsets,
)

internal fun providedInsets(geometry: CarGeometry): ScreenInsets =
    railPlacement(geometry).providedInsets

internal fun systemUiLayout(geometry: CarGeometry, apps: ScreenRect): SystemUiLayout {
    val rail = railPlacement(geometry)
    val safeArea = ScreenRect(0, 0, geometry.width, geometry.height).inset(geometry.safeInsets)
    return SystemUiLayout(
        geometry.isDriverOnRight,
        rail.side,
        rail.strip.intersect(safeArea),
        apps,
    )
}

private fun railPlacement(geometry: CarGeometry): RailPlacement {
    val width = geometry.width
    val height = geometry.height
    val stable = geometry.stableInsets
    val thickness =
        (RAIL_THICKNESS_DP.toDouble() * geometry.densityDpi / DisplayMetrics.DENSITY_DEFAULT)
            .roundToInt()
    val side =
        railSide(
            width - stable.left - stable.right,
            height - stable.top - stable.bottom,
            thickness,
            geometry.isDriverOnRight,
        )
    return when (side) {
        RailSide.Left -> {
            val edge = stable.left + thickness
            RailPlacement(side, ScreenRect(0, 0, edge, height), ScreenInsets(edge, 0, 0, 0))
        }
        RailSide.Right -> {
            val edge = width - stable.right - thickness
            RailPlacement(
                side,
                ScreenRect(edge, 0, width, height),
                ScreenInsets(0, 0, width - edge, 0),
            )
        }
        RailSide.Bottom -> {
            val edge = height - stable.bottom - thickness
            RailPlacement(
                side,
                ScreenRect(0, edge, width, height),
                ScreenInsets(0, 0, 0, height - edge),
            )
        }
    }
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
