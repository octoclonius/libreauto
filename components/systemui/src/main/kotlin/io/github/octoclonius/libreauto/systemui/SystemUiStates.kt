package io.github.octoclonius.libreauto.systemui

import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.car.api.ScreenRect

internal data class SystemUiScreen(val geometry: CarGeometry, val apps: ScreenRect)

internal data class CarTasksState(val tasks: List<CarTask>, val frontTaskId: Int?) {
    companion object {
        val NONE = CarTasksState(emptyList(), null)
    }
}

internal fun movesToCluster(
    tappedTaskId: Int,
    tasks: CarTasksState,
    isAppCovered: Boolean,
    isClusterProjected: Boolean,
): Boolean = isClusterProjected && !isAppCovered && tasks.frontTaskId == tappedTaskId
