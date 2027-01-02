package io.github.octoclonius.libreauto.projection.display

import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect

internal val NO_INSETS = ScreenInsets(0, 0, 0, 0)

internal val CarGeometry.screen: ScreenRect
    get() = ScreenRect(0, 0, width, height)

internal val ScreenRect.width: Int
    get() = right - left

internal val ScreenRect.height: Int
    get() = bottom - top

internal val ScreenRect.isEmpty: Boolean
    get() = width <= 0 || height <= 0

internal fun ScreenRect.contains(x: Int, y: Int): Boolean =
    x in left until right && y in top until bottom

internal fun ScreenRect.inset(insets: ScreenInsets): ScreenRect =
    ScreenRect(left + insets.left, top + insets.top, right - insets.right, bottom - insets.bottom)

internal fun ScreenInsets.union(other: ScreenInsets): ScreenInsets =
    ScreenInsets(
        maxOf(left, other.left),
        maxOf(top, other.top),
        maxOf(right, other.right),
        maxOf(bottom, other.bottom),
    )
