package io.github.octoclonius.libreauto.privileged.display

import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.hardware.display.VirtualDisplayConfig
import android.view.Surface
import io.github.octoclonius.libreauto.privileged.api.DisplaySize
import java.util.concurrent.Executor

internal fun createVirtualDisplay(
    device: AutoCloseable,
    name: String,
    surface: Surface,
    size: DisplaySize,
    isInteractive: Boolean,
): VirtualDisplay {
    val stealTopFocusFlag =
        if (isInteractive) 0 else hiddenFlag("VIRTUAL_DISPLAY_FLAG_STEAL_TOP_FOCUS_DISABLED")
    val builder =
        VirtualDisplayConfig.Builder(name, size.width, size.height, size.densityDpi)
            .setFlags(
                DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC or
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY or
                    hiddenFlag("VIRTUAL_DISPLAY_FLAG_TRUSTED") or
                    stealTopFocusFlag
            )
            .setSurface(surface)
    builder.javaClass
        .getMethod("setHomeSupported", Boolean::class.javaPrimitiveType)
        .invoke(builder, isInteractive)
    builder.javaClass
        .getMethod("setIgnoreActivitySizeRestrictions", Boolean::class.javaPrimitiveType)
        .invoke(builder, true)
    return device.javaClass
        .getMethod(
            "createVirtualDisplay",
            VirtualDisplayConfig::class.java,
            Executor::class.java,
            VirtualDisplay.Callback::class.java,
        )
        .invoke(device, builder.build(), null, null) as VirtualDisplay?
        ?: error("The virtual device created no display")
}

private fun hiddenFlag(name: String): Int = DisplayManager::class.java.getField(name).getInt(null)
