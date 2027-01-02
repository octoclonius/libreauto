package io.github.octoclonius.libreauto.systemui

import android.graphics.Insets
import android.graphics.Rect
import androidx.compose.ui.unit.dp
import io.github.octoclonius.libreauto.car.component.CarGeometry
import io.github.octoclonius.libreauto.car.designsystem.theme.roundToCarPx

internal const val RAIL_THICKNESS_DP = 80

internal enum class RailSide {
    Left,
    Right,
    Bottom,
}

internal data class SystemUiLayout(
    val isDriverOnRight: Boolean,
    val railSide: RailSide,
    val rail: Rect,
    val apps: Rect,
)

private class RailPlacement(val side: RailSide, val strip: Rect, val providedInsets: Insets)

internal fun providedInsets(geometry: CarGeometry, isDriverOnRight: Boolean): Insets =
    railPlacement(geometry, isDriverOnRight).providedInsets

internal fun systemUiLayout(
    geometry: CarGeometry,
    apps: Rect,
    isDriverOnRight: Boolean,
): SystemUiLayout {
    val rail = railPlacement(geometry, isDriverOnRight)
    val safeArea = Rect(0, 0, geometry.width, geometry.height).apply { inset(geometry.safeInsets) }
    return SystemUiLayout(
        isDriverOnRight,
        rail.side,
        rail.strip.clippedTo(safeArea),
        apps,
    )
}

private fun railPlacement(geometry: CarGeometry, isDriverOnRight: Boolean): RailPlacement {
    val width = geometry.width
    val height = geometry.height
    val stable = geometry.stableInsets
    val thickness = RAIL_THICKNESS_DP.dp.roundToCarPx(geometry.densityDpi)
    val side =
        railSide(
            width - stable.left - stable.right,
            height - stable.top - stable.bottom,
            thickness,
            isDriverOnRight,
        )
    return when (side) {
        RailSide.Left -> {
            val edge = stable.left + thickness
            RailPlacement(side, Rect(0, 0, edge, height), Insets.of(edge, 0, 0, 0))
        }
        RailSide.Right -> {
            val edge = width - stable.right - thickness
            RailPlacement(side, Rect(edge, 0, width, height), Insets.of(0, 0, width - edge, 0))
        }
        RailSide.Bottom -> {
            val edge = height - stable.bottom - thickness
            RailPlacement(side, Rect(0, edge, width, height), Insets.of(0, 0, 0, height - edge))
        }
    }
}

private fun Rect.clippedTo(other: Rect): Rect {
    val left = maxOf(left, other.left)
    val top = maxOf(top, other.top)
    return Rect(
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
