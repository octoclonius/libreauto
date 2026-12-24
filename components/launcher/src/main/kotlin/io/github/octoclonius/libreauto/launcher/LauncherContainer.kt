package io.github.octoclonius.libreauto.launcher

import android.content.Context
import io.github.octoclonius.libreauto.launcher.apps.PhoneAppsRepository
import io.github.octoclonius.libreauto.launcher.home.HomeAppsRepository
import io.github.octoclonius.libreauto.launcher.home.HomeState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

internal class LauncherContainer(context: Context) {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val carDensityRepository = CarDensityRepository()
    val phoneAppsRepository =
        PhoneAppsRepository(context, carDensityRepository.carDensity, applicationScope)
    val homeAppsRepository = HomeAppsRepository(context, phoneAppsRepository, applicationScope)
    internal val homeState = HomeState()

    interface Provider {
        val launcherContainer: LauncherContainer
    }
}

internal val Context.launcherContainer: LauncherContainer
    get() = (applicationContext as LauncherContainer.Provider).launcherContainer
