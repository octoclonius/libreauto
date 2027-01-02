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
        lifecycleScope.launch { launcherContainer.homeState.exits.collect { showCarScreen() } }
    }

    override fun onCarDensityChanged(densityDpi: Int) {
        launcherContainer.carRepository.onDensityChanged(densityDpi)
    }

    override fun onNativeUiAffordanceChanged(hasNativeUiAffordance: Boolean) {
        launcherContainer.carRepository.onNativeUiAffordanceChanged(hasNativeUiAffordance)
    }

    override fun onCloseAllApps() {
        launcherContainer.homeState.closeAllApps()
    }
}
