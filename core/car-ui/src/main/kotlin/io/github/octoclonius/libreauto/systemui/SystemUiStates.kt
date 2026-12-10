package io.github.octoclonius.libreauto.systemui

import android.view.Surface
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.car.api.ScreenRect

internal data class SystemUiSurface(
    val surface: Surface,
    val width: Int,
    val height: Int,
    val densityDpi: Int,
)

internal data class SystemUiScreen(val geometry: CarGeometry, val apps: ScreenRect)

internal data class CarTasksState(val tasks: List<CarTask>, val frontTaskId: Int?) {
    companion object {
        val NONE = CarTasksState(emptyList(), null)
    }
}
