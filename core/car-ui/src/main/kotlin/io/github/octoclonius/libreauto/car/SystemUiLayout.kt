package io.github.octoclonius.libreauto.car

import android.util.DisplayMetrics
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.NO_INSETS
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.car.api.width
import kotlin.math.roundToInt

internal const val RAIL_THICKNESS_DP = 80

enum class RailSide {
    Left,
    Right,
    Bottom,
}

internal data class SystemUiLayout(
    val railSide: RailSide,
    val rail: ScreenRect,
    val railContentInsets: ScreenInsets,
    val apps: ScreenRect,
)

fun carUiAppsArea(geometry: CarGeometry): ScreenRect = systemUiLayout(geometry).apps

internal fun systemUiLayout(geometry: CarGeometry): SystemUiLayout {
    val width = geometry.width
    val height = geometry.height
    val permanent = geometry.stableInsets.union(cutoutColumn(geometry))
    val covered = permanent.union(geometry.contentInsets)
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
    val (rail, besideRail) =
        when (side) {
            RailSide.Left -> {
                val edge = permanent.left + thickness
                ScreenRect(0, 0, edge, height) to ScreenRect(edge, 0, width, height)
            }
            RailSide.Right -> {
                val edge = width - permanent.right - thickness
                ScreenRect(edge, 0, width, height) to ScreenRect(0, 0, edge, height)
            }
            RailSide.Bottom -> {
                val edge = height - permanent.bottom - thickness
                ScreenRect(0, edge, width, height) to ScreenRect(0, 0, width, edge)
            }
        }
    return SystemUiLayout(
        side,
        rail,
        covered.within(rail, width, height),
        besideRail.inset(covered.within(besideRail, width, height)),
    )
}

private fun cutoutColumn(geometry: CarGeometry): ScreenInsets {
    val cutout = geometry.cutouts.firstOrNull() ?: return NO_INSETS
    if (cutout.width <= 0 || cutout.width >= geometry.width) return NO_INSETS
    return if (cutout.left == 0) {
        ScreenInsets(cutout.width, 0, 0, 0)
    } else {
        ScreenInsets(0, 0, cutout.width, 0)
    }
}

private fun ScreenInsets.union(other: ScreenInsets): ScreenInsets =
    ScreenInsets(
        maxOf(left, other.left),
        maxOf(top, other.top),
        maxOf(right, other.right),
        maxOf(bottom, other.bottom),
    )

private fun ScreenInsets.within(area: ScreenRect, width: Int, height: Int): ScreenInsets =
    ScreenInsets(
        (left - area.left).coerceAtLeast(0),
        (top - area.top).coerceAtLeast(0),
        (right - (width - area.right)).coerceAtLeast(0),
        (bottom - (height - area.bottom)).coerceAtLeast(0),
    )

private fun ScreenRect.inset(insets: ScreenInsets): ScreenRect =
    ScreenRect(left + insets.left, top + insets.top, right - insets.right, bottom - insets.bottom)

private fun railSide(width: Int, height: Int, thickness: Int, isDriverOnRight: Boolean): RailSide =
    when {
        width - thickness <= height -> RailSide.Bottom
        isDriverOnRight -> RailSide.Right
        else -> RailSide.Left
    }
