package io.github.octoclonius.libreauto.systemui

import io.github.octoclonius.libreauto.car.api.ScreenRect

internal fun touchableRegions(
    layout: SystemUiLayout,
    isClosingApp: Boolean,
    isQuickSettingsOpen: Boolean,
    isCallScreenShown: Boolean,
    popUp: ScreenRect?,
): List<ScreenRect> = buildList {
    add(layout.rail)
    if (isClosingApp || isQuickSettingsOpen || isCallScreenShown) add(layout.apps)
    popUp?.let(::add)
}
