package io.github.octoclonius.libreauto.projection.input

import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.privileged.api.MAX_POINTERS
import io.github.octoclonius.libreauto.privileged.api.Touch
import io.github.octoclonius.libreauto.privileged.api.TouchPointer
import io.github.octoclonius.libreauto.protocol.input.InputReport
import io.github.octoclonius.libreauto.protocol.input.PointerAction
import io.github.octoclonius.libreauto.protocol.media.VideoFormat

private val KNOWN_ACTIONS =
    setOf(
        PointerAction.DOWN,
        PointerAction.UP,
        PointerAction.MOVED,
        PointerAction.POINTER_DOWN,
        PointerAction.POINTER_UP,
    )

internal fun touch(report: InputReport): Touch? {
    val event = report.touch_event ?: return null
    val pointers =
        event.pointer_data.map {
            TouchPointer(it.pointer_id ?: return null, it.x ?: return null, it.y ?: return null)
        }
    val actionIndex = event.action_index ?: 0
    if (actionIndex !in pointers.indices) return null
    if (pointers.any { it.id !in 0 until MAX_POINTERS }) return null
    val action = event.action?.takeIf { it in KNOWN_ACTIONS } ?: PointerAction.DOWN
    return Touch(action, actionIndex, pointers)
}

internal fun Touch.onDisplay(format: VideoFormat): Touch =
    copy(
        pointers =
            pointers.map {
                it.copy(x = format.displayX(it.x), y = format.displayY(it.y))
            }
    )

internal fun Touch.relativeTo(area: ScreenRect): Touch =
    copy(pointers = pointers.map { it.copy(x = it.x - area.left, y = it.y - area.top) })
