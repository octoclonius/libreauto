package io.github.octoclonius.libreauto.projection.display

import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.ScreenRect

fun interface SystemUiLayoutProvider {
    fun appsArea(geometry: CarGeometry): ScreenRect
}
