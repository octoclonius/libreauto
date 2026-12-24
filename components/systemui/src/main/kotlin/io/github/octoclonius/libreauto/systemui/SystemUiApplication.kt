package io.github.octoclonius.libreauto.systemui

import android.app.Application

internal class SystemUiApplication : Application(), SystemUiContainer.Provider {

    lateinit var container: SystemUiContainer
        private set

    override val systemUiContainer: SystemUiContainer
        get() = container

    override fun onCreate() {
        super.onCreate()
        container = SystemUiContainer(this)
    }
}
