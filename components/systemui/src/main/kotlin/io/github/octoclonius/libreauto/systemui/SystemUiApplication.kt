package io.github.octoclonius.libreauto.systemui

import android.app.Application

internal class SystemUiApplication : Application(), SystemUiContainer.Provider {

    override lateinit var systemUiContainer: SystemUiContainer
        private set

    override fun onCreate() {
        super.onCreate()
        systemUiContainer = SystemUiContainer(this)
    }
}
