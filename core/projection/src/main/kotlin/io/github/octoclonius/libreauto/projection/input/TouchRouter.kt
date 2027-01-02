package io.github.octoclonius.libreauto.projection.input

import io.github.octoclonius.libreauto.privileged.api.Touch
import io.github.octoclonius.libreauto.projection.display.CarLayout
import io.github.octoclonius.libreauto.projection.display.contains
import io.github.octoclonius.libreauto.projection.display.screen
import io.github.octoclonius.libreauto.protocol.input.PointerAction

internal enum class TouchTarget {
    Apps,
    SystemUi,
}

internal data class RoutedTouch(val target: TouchTarget, val touch: Touch)

internal class TouchRouter {

    private var target: TouchTarget? = null
    private var isInGesture = false

    fun route(
        touch: Touch,
        layout: CarLayout,
        isSystemUiAt: (x: Int, y: Int) -> Boolean,
    ): RoutedTouch? {
        val onDisplay = touch.onDisplay(layout.format)
        if (touch.action == PointerAction.DOWN || !isInGesture) {
            target = targetAt(onDisplay, layout, isSystemUiAt)
        }
        isInGesture = touch.action != PointerAction.UP
        val routed = target ?: return null
        val area = if (routed == TouchTarget.SystemUi) layout.systemUi else layout.apps
        return RoutedTouch(routed, onDisplay.relativeTo(area))
    }

    private fun targetAt(
        touch: Touch,
        layout: CarLayout,
        isSystemUiAt: (x: Int, y: Int) -> Boolean,
    ): TouchTarget? {
        val pointer = touch.pointers[touch.actionIndex]
        return when {
            !layout.geometry.screen.contains(pointer.x, pointer.y) -> null
            !layout.apps.contains(pointer.x, pointer.y) -> TouchTarget.SystemUi
            isSystemUiAt(pointer.x, pointer.y) -> TouchTarget.SystemUi
            else -> TouchTarget.Apps
        }
    }
}
