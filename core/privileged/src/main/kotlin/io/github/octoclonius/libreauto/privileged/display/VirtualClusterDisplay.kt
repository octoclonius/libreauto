package io.github.octoclonius.libreauto.privileged.display

import android.companion.virtual.VirtualDeviceManager.VirtualDevice
import android.hardware.display.VirtualDisplay
import android.util.Log
import android.view.Surface
import io.github.octoclonius.libreauto.privileged.api.DisplaySize
import java.io.Closeable

internal class VirtualClusterDisplay private constructor(private val display: VirtualDisplay) :
    Closeable {

    companion object {
        private const val TAG = "VirtualClusterDisplay"
        private const val NAME = "LibreAuto cluster"

        fun create(
            device: VirtualDevice,
            surface: Surface,
            size: DisplaySize,
        ): VirtualClusterDisplay {
            val display = createVirtualDisplay(device, NAME, surface, size, isInteractive = false)
            Log.i(TAG, "Created the cluster display ${display.display.displayId}: $size")
            return VirtualClusterDisplay(display)
        }
    }

    val id: Int = display.display.displayId

    fun resize(size: DisplaySize) {
        display.resize(size.width, size.height, size.densityDpi)
        Log.i(TAG, "Resized the cluster display $id to $size")
    }

    override fun close() {
        display.release()
        Log.i(TAG, "Released the cluster display $id")
    }
}
