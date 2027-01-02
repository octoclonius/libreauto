package io.github.octoclonius.libreauto.launcher

import androidx.lifecycle.lifecycleScope
import io.github.octoclonius.libreauto.car.component.CarLauncherService
import kotlinx.coroutines.launch

internal class LauncherService : CarLauncherService() {

    override fun onCreate() {
        super.onCreate()
        lifecycleScope.launch {
            launcherContainer.homeState.isAllAppsOpen.collect(::notifyAllAppsOpenChanged)
        }
    }

    override fun onCarDensityChanged(densityDpi: Int) {
        launcherContainer.carDensityRepository.onCarDensityChanged(densityDpi)
    }

    override fun onCloseAllApps() {
        launcherContainer.homeState.closeAllApps()
    }
}
