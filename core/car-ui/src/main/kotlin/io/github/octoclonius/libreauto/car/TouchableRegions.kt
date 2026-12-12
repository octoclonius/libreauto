package io.github.octoclonius.libreauto.car

import android.graphics.Rect
import io.github.octoclonius.libreauto.projection.display.SystemUiLayout

internal fun touchableRegions(
    layout: SystemUiLayout,
    isClosingApp: Boolean,
    isQuickSettingsOpen: Boolean,
    isCallScreenShown: Boolean,
    popUp: Rect?,
): List<Rect> = buildList {
    add(layout.rail)
    if (isClosingApp || isQuickSettingsOpen || isCallScreenShown) add(layout.apps)
    popUp?.let(::add)
}
