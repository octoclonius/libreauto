package io.github.octoclonius.libreauto

import android.app.Application
import io.github.octoclonius.libreauto.projection.ProjectionContainer

internal open class LibreAutoApplication : Application(), ProjectionContainer.Provider {

    lateinit var container: AppContainer
        private set

    override val projectionContainer: ProjectionContainer
        get() = container.projectionContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.projectionContainer.privilegedServiceConnection.start()
        container.projectionContainer.phoneCalls.start()
        container.projectionContainer.carLauncherRepository.start()
        container.projectionContainer.carSystemUiRepository.start()
        container.projectionContainer.carSystemUiCallAccess.start()
        container.projectionContainer.permissionsRepository.start()
    }
}
