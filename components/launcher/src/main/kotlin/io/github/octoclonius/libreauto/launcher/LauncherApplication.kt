package io.github.octoclonius.libreauto.launcher

import android.app.Application

class LauncherApplication : Application(), LauncherContainer.Provider {

    lateinit var container: LauncherContainer
        private set

    override val launcherContainer: LauncherContainer
        get() = container

    override fun onCreate() {
        super.onCreate()
        container = LauncherContainer(this)
        container.phoneAppsRepository.start()
    }
}
