package io.github.octoclonius.libreauto.projection.display

import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.car.api.height
import io.github.octoclonius.libreauto.car.api.inset
import io.github.octoclonius.libreauto.car.api.width

internal val NO_INSETS = ScreenInsets(0, 0, 0, 0)

internal val ScreenRect.isEmpty: Boolean
    get() = width <= 0 || height <= 0

internal fun ScreenRect.contains(x: Int, y: Int): Boolean =
    x in left until right && y in top until bottom

internal fun ScreenInsets.union(other: ScreenInsets): ScreenInsets =
    ScreenInsets(
        maxOf(left, other.left),
        maxOf(top, other.top),
        maxOf(right, other.right),
        maxOf(bottom, other.bottom),
    )

internal fun CarGeometry.appsArea(providedInsets: ScreenInsets): ScreenRect =
    ScreenRect(0, 0, width, height).inset(safeInsets.union(providedInsets))
