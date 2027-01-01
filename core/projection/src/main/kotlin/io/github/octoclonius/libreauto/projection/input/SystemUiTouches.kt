package io.github.octoclonius.libreauto.projection.input

import android.util.Log
import android.view.InputDevice
import android.view.MotionEvent
import io.github.octoclonius.libreauto.privileged.api.Touch
import io.github.octoclonius.libreauto.protocol.input.PointerAction
import java.util.concurrent.TimeUnit

internal class SystemUiTouches(private val deliver: (MotionEvent) -> Boolean) {

    companion object {
        private const val TAG = "SystemUiTouches"
    }

    private var downTimeMillis = 0L

    fun send(eventTimeNanos: Long, touch: Touch) {
        val eventTimeMillis = TimeUnit.NANOSECONDS.toMillis(eventTimeNanos)
        if (touch.action == PointerAction.DOWN) downTimeMillis = eventTimeMillis
        val event =
            MotionEvent.obtain(
                downTimeMillis,
                eventTimeMillis,
                motionAction(touch),
                touch.pointers.size,
                Array(touch.pointers.size) { index ->
                    MotionEvent.PointerProperties().apply {
                        id = touch.pointers[index].id
                        toolType = MotionEvent.TOOL_TYPE_FINGER
                    }
                },
                Array(touch.pointers.size) { index ->
                    MotionEvent.PointerCoords().apply {
                        x = touch.pointers[index].x.toFloat()
                        y = touch.pointers[index].y.toFloat()
                        pressure = 1f
                        size = 1f
                    }
                },
                0,
                0,
                1f,
                1f,
                0,
                0,
                InputDevice.SOURCE_TOUCHSCREEN,
                0,
            )
        val isDelivered = deliver(event)
        event.recycle()
        if (!isDelivered) Log.w(TAG, "Dropped the touch $touch: the car system UI didn't take it")
    }

    private fun motionAction(touch: Touch): Int =
        when (touch.action) {
            PointerAction.POINTER_DOWN,
            PointerAction.POINTER_UP ->
                touch.action or (touch.actionIndex shl MotionEvent.ACTION_POINTER_INDEX_SHIFT)
            else -> touch.action
        }
}
