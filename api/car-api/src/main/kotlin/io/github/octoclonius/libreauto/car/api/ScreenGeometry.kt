package io.github.octoclonius.libreauto.car.api

val NO_INSETS = ScreenInsets(0, 0, 0, 0)

val ScreenRect.width: Int
    get() = right - left

val ScreenRect.height: Int
    get() = bottom - top

val ScreenRect.isEmpty: Boolean
    get() = width <= 0 || height <= 0

fun ScreenRect.contains(x: Int, y: Int): Boolean = x in left until right && y in top until bottom

fun ScreenRect.inset(insets: ScreenInsets): ScreenRect =
    ScreenRect(left + insets.left, top + insets.top, right - insets.right, bottom - insets.bottom)

fun ScreenInsets.union(other: ScreenInsets): ScreenInsets =
    ScreenInsets(
        maxOf(left, other.left),
        maxOf(top, other.top),
        maxOf(right, other.right),
        maxOf(bottom, other.bottom),
    )

val CarGeometry.cutoutInsets: ScreenInsets
    get() {
        val cutout = cutouts.firstOrNull() ?: return NO_INSETS
        if (cutout.width <= 0 || cutout.width >= width) return NO_INSETS
        return if (cutout.left == 0) {
            ScreenInsets(cutout.width, 0, 0, 0)
        } else {
            ScreenInsets(0, 0, cutout.width, 0)
        }
    }

val CarGeometry.safeInsets: ScreenInsets
    get() = stableInsets.union(contentInsets).union(cutoutInsets)

fun CarGeometry.appsArea(providedInsets: ScreenInsets): ScreenRect =
    ScreenRect(0, 0, width, height).inset(safeInsets.union(providedInsets))
