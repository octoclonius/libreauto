package io.github.octoclonius.libreauto

import android.app.Application
import io.github.octoclonius.libreauto.projection.ProjectionContainer
import io.github.octoclonius.libreauto.systemui.CarContainer

open class LibreAutoApplication :
    Application(), ProjectionContainer.Provider, CarContainer.Provider {

    lateinit var container: AppContainer
        private set

    override val projectionContainer: ProjectionContainer
        get() = container.projectionContainer

    override val carContainer: CarContainer
        get() = container.carContainer

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.projectionContainer.privilegedServiceConnection.start()
        container.projectionContainer.phoneCalls.start()
        container.projectionContainer.permissionsRepository.start()
    }
}
