package io.github.octoclonius.libreauto.car.api

val NO_INSETS = ScreenInsets(0, 0, 0, 0)

val ScreenRect.width: Int
    get() = right - left

val ScreenRect.height: Int
    get() = bottom - top

fun ScreenRect.contains(x: Int, y: Int): Boolean = x in left until right && y in top until bottom
