package io.github.octoclonius.libreauto.launcher

import android.app.Application

internal class LauncherApplication : Application(), LauncherContainer.Provider {

    override lateinit var launcherContainer: LauncherContainer
        private set

    override fun onCreate() {
        super.onCreate()
        launcherContainer = LauncherContainer(this)
    }
}
