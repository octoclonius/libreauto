package io.github.octoclonius.libreauto

import io.github.octoclonius.libreauto.projection.DebugCarService

internal class DebugApplication : LibreAutoApplication() {
    override fun onCreate() {
        super.onCreate()
        DebugCarService.start(this)
    }
}
