package io.github.octoclonius.libreauto.privileged.input

import android.view.MotionEvent
import io.github.octoclonius.libreauto.privileged.api.Touch

internal data class TouchscreenEvent(val pointerId: Int, val action: Int, val x: Int, val y: Int)

internal fun touchscreenEvents(touch: Touch): List<TouchscreenEvent> =
    touch.pointers.mapIndexed { index, pointer ->
        val action =
            if (index == touch.actionIndex) fingerAction(touch.action) else MotionEvent.ACTION_MOVE
        TouchscreenEvent(pointer.id, action, pointer.x, pointer.y)
    }

private fun fingerAction(action: Int): Int =
    when (action) {
        MotionEvent.ACTION_POINTER_DOWN -> MotionEvent.ACTION_DOWN
        MotionEvent.ACTION_POINTER_UP -> MotionEvent.ACTION_UP
        else -> action
    }
