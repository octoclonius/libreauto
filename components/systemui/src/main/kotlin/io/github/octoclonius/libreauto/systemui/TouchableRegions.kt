package io.github.octoclonius.libreauto.systemui

import android.graphics.Rect

internal fun touchableRegions(
    layout: SystemUiLayout,
    isClosingApp: Boolean,
    isQuickSettingsOpen: Boolean,
    isCallScreenShown: Boolean,
    popUp: Rect?,
): List<Rect> = buildList {
    if (isClosingApp || isQuickSettingsOpen || isCallScreenShown) add(layout.apps)
    popUp?.let(::add)
}
