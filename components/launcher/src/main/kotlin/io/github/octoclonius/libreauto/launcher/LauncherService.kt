package io.github.octoclonius.libreauto.launcher

import io.github.octoclonius.libreauto.car.component.CarLauncherService

class LauncherService : CarLauncherService() {
    override fun onCarDensityChanged(densityDpi: Int) {
        launcherContainer.carDensityRepository.onCarDensityChanged(densityDpi)
    }
}
