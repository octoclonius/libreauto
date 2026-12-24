package io.github.octoclonius.libreauto.privileged.input

import android.companion.virtual.VirtualDeviceManager.VirtualDevice
import android.hardware.input.VirtualTouchEvent
import android.hardware.input.VirtualTouchscreen
import android.hardware.input.VirtualTouchscreenConfig
import io.github.octoclonius.libreauto.privileged.api.DisplaySize
import io.github.octoclonius.libreauto.privileged.api.Touch
import java.io.Closeable

internal class VirtualCarTouchscreen
private constructor(private val touchscreen: VirtualTouchscreen) : Closeable {

    companion object {
        private const val NAME = "LibreAuto touchscreen"
        private const val PRESSURE = 255f

        fun create(
            device: VirtualDevice,
            displayId: Int,
            size: DisplaySize,
        ): VirtualCarTouchscreen {
            val config =
                VirtualTouchscreenConfig.Builder(size.width, size.height)
                    .setAssociatedDisplayId(displayId)
                    .setInputDeviceName(NAME)
                    .build()
            return VirtualCarTouchscreen(device.createVirtualTouchscreen(config))
        }
    }

    fun onTouch(eventTimeNanos: Long, touch: Touch) {
        for (event in touchscreenEvents(touch)) send(event, eventTimeNanos)
    }

    override fun close() {
        touchscreen.close()
    }

    private fun send(event: TouchscreenEvent, eventTimeNanos: Long) {
        touchscreen.sendTouchEvent(
            VirtualTouchEvent.Builder()
                .setPointerId(event.pointerId)
                .setToolType(VirtualTouchEvent.TOOL_TYPE_FINGER)
                .setAction(event.action)
                .setX(event.x.toFloat())
                .setY(event.y.toFloat())
                .setPressure(PRESSURE)
                .setEventTimeNanos(eventTimeNanos)
                .build()
        )
    }
}
