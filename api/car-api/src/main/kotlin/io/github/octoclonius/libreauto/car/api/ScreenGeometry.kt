package io.github.octoclonius.libreauto.car.api

val ScreenRect.width: Int
    get() = right - left

val ScreenRect.height: Int
    get() = bottom - top

fun ScreenRect.inset(insets: ScreenInsets): ScreenRect =
    ScreenRect(left + insets.left, top + insets.top, right - insets.right, bottom - insets.bottom)
