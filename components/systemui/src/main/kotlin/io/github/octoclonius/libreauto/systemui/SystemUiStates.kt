package io.github.octoclonius.libreauto.systemui

import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.car.api.ScreenRect

internal data class SystemUiScreen(val geometry: CarGeometry, val apps: ScreenRect)

internal data class CarTasksState(val tasks: List<CarTask>, val isAppInFront: Boolean) {
    companion object {
        val NONE = CarTasksState(emptyList(), isAppInFront = false)
    }

    val frontTaskId: Int?
        get() = tasks.firstOrNull { it.isInFront }?.taskId
}

internal fun movesToCluster(
    tappedTaskId: Int,
    tasks: CarTasksState,
    isAppCovered: Boolean,
    isClusterProjected: Boolean,
): Boolean = isClusterProjected && !isAppCovered && tasks.frontTaskId == tappedTaskId
