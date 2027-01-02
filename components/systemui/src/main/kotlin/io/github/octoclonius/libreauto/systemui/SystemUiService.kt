package io.github.octoclonius.libreauto.systemui

import android.graphics.Insets
import io.github.octoclonius.libreauto.car.component.CarGeometry
import io.github.octoclonius.libreauto.car.component.CarInfo
import io.github.octoclonius.libreauto.car.component.CarSystemUiService
import io.github.octoclonius.libreauto.car.component.CarSystemUiSession
import io.github.octoclonius.libreauto.car.component.CarSystemUiSessionParameters

internal class SystemUiService : CarSystemUiService() {

    override fun onGetProvidedInsets(car: CarInfo, geometry: CarGeometry): Insets =
        providedInsets(geometry, car.isDriverOnRight)

    override fun onCreateSession(parameters: CarSystemUiSessionParameters): CarSystemUiSession =
        SystemUiSession(applicationContext, systemUiContainer, parameters)
}
