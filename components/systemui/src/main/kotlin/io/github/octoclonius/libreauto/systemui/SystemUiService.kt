package io.github.octoclonius.libreauto.systemui

import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.component.CarSystemUiService
import io.github.octoclonius.libreauto.car.component.CarSystemUiSession
import io.github.octoclonius.libreauto.car.component.CarSystemUiSessionParameters

internal class SystemUiService : CarSystemUiService() {

    override fun getProvidedInsets(geometry: CarGeometry): ScreenInsets = providedInsets(geometry)

    override fun onCreateSession(parameters: CarSystemUiSessionParameters): CarSystemUiSession =
        SystemUiSession(applicationContext, systemUiContainer, parameters)
}
