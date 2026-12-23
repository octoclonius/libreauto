package io.github.octoclonius.libreauto.privileged.display

import android.hardware.display.VirtualDisplay
import android.util.Log
import android.view.Surface
import java.io.Closeable

internal class VirtualClusterDisplay private constructor(private val display: VirtualDisplay) :
    Closeable {

    companion object {
        private const val TAG = "VirtualClusterDisplay"
        private const val NAME = "LibreAuto cluster"

        fun create(
            device: AutoCloseable,
            surface: Surface,
            width: Int,
            height: Int,
            densityDpi: Int,
        ): VirtualClusterDisplay {
            val display =
                createVirtualDisplay(
                    device,
                    NAME,
                    surface,
                    width,
                    height,
                    densityDpi,
                    isInteractive = false,
                )
            Log.i(
                TAG,
                "Created the cluster display ${display.display.displayId}: ${width}x$height at " +
                    "$densityDpi dpi",
            )
            return VirtualClusterDisplay(display)
        }
    }

    val id: Int = display.display.displayId

    fun resize(width: Int, height: Int, densityDpi: Int) {
        display.resize(width, height, densityDpi)
        Log.i(TAG, "Resized the cluster display $id to ${width}x$height at $densityDpi dpi")
    }

    override fun close() {
        display.release()
        Log.i(TAG, "Released the cluster display $id")
    }
}
