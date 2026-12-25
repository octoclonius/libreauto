package io.github.octoclonius.libreauto.privileged.display

import android.companion.virtual.VirtualDeviceManager
import android.companion.virtual.VirtualDeviceManager.VirtualDevice
import android.companion.virtual.VirtualDeviceParams
import android.content.ComponentName
import android.content.Context
import android.hardware.display.VirtualDisplay
import android.util.Log
import android.view.Surface
import io.github.octoclonius.libreauto.privileged.Closer
import io.github.octoclonius.libreauto.privileged.api.DisplaySize
import io.github.octoclonius.libreauto.privileged.api.Touch
import io.github.octoclonius.libreauto.privileged.identityCall
import io.github.octoclonius.libreauto.privileged.input.VirtualCarTouchscreen
import java.io.Closeable

internal class VirtualCarDisplay
private constructor(
    private val closer: Closer,
    private val device: VirtualDevice,
    private val display: VirtualDisplay,
    private var touchscreen: VirtualCarTouchscreen?,
) : Closeable {

    companion object {
        private const val TAG = "VirtualCarDisplay"
        private const val NAME = "LibreAuto"

        fun create(
            context: Context,
            association: CompanionAssociation,
            ambientDisplay: AmbientDisplay,
            surface: Surface,
            size: DisplaySize,
            home: ComponentName,
        ): VirtualCarDisplay {
            val closer = Closer(TAG)
            try {
                val associationId = association.acquire()
                closer.register("Releasing the companion association $associationId") {
                    association.release(associationId)
                }
                val device = createDevice(context, associationId, home)
                closer.register("Closing the virtual device", device::close)
                closer.register("Allowing the phone's ambient display again", ambientDisplay::allow)
                val display =
                    createVirtualDisplay(device, NAME, surface, size, isInteractive = true)
                closer.register("Releasing the display", display::release)
                val id = display.display.displayId
                val touchscreen = VirtualCarTouchscreen.create(device, id, size)
                identityCall(TAG, "Suppressing the phone's ambient display") {
                    ambientDisplay.suppress()
                }
                Log.i(TAG, "Created the display $id with a touchscreen: $size, home $home")
                return VirtualCarDisplay(closer, device, display, touchscreen)
            } catch (e: Throwable) {
                closer.close()
                throw e
            }
        }

        private fun createDevice(
            context: Context,
            associationId: Int,
            home: ComponentName,
        ): VirtualDevice {
            val params =
                VirtualDeviceParams.Builder()
                    .setName(NAME)
                    .setLockState(VirtualDeviceParams.LOCK_STATE_ALWAYS_UNLOCKED)
                    .setHomeComponent(home)
                    .build()
            return context
                .getSystemService(VirtualDeviceManager::class.java)
                .createVirtualDevice(associationId, params)
        }
    }

    val id: Int = display.display.displayId

    init {
        closer.register("Closing the touchscreen of the display $id") { touchscreen?.close() }
    }

    fun resize(size: DisplaySize) {
        touchscreen?.close()
        touchscreen = null
        display.resize(size.width, size.height, size.densityDpi)
        touchscreen = VirtualCarTouchscreen.create(device, id, size)
        Log.i(TAG, "Resized the display $id to $size")
    }

    fun createClusterDisplay(surface: Surface, size: DisplaySize): VirtualClusterDisplay =
        VirtualClusterDisplay.create(device, surface, size)

    fun onTouch(eventTimeNanos: Long, touch: Touch) {
        val current = touchscreen
        if (current == null) {
            Log.w(TAG, "Dropped a touch: the display $id has no touchscreen")
            return
        }
        current.onTouch(eventTimeNanos, touch)
    }

    override fun close() {
        closer.close()
        Log.i(TAG, "Released the display $id")
    }
}
