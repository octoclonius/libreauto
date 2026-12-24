package io.github.octoclonius.libreauto.privileged.display

import android.annotation.SuppressLint
import android.companion.virtual.VirtualDeviceManager.VirtualDevice
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.hardware.display.VirtualDisplayConfig
import android.view.Surface
import io.github.octoclonius.libreauto.privileged.api.DisplaySize

@SuppressLint("WrongConstant")
internal fun createVirtualDisplay(
    device: VirtualDevice,
    name: String,
    surface: Surface,
    size: DisplaySize,
    isInteractive: Boolean,
): VirtualDisplay {
    val stealTopFocusFlag =
        if (isInteractive) 0 else DisplayManager.VIRTUAL_DISPLAY_FLAG_STEAL_TOP_FOCUS_DISABLED
    val config =
        VirtualDisplayConfig.Builder(name, size.width, size.height, size.densityDpi)
            .setFlags(
                DisplayManager.VIRTUAL_DISPLAY_FLAG_PUBLIC or
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY or
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_TRUSTED or
                    stealTopFocusFlag
            )
            .setSurface(surface)
            .setHomeSupported(isInteractive)
            .setIgnoreActivitySizeRestrictions(true)
            .build()
    return checkNotNull(device.createVirtualDisplay(config, null, null)) {
        "The virtual device created no display"
    }
}
