package io.github.octoclonius.libreauto.projection.display

import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.projection.video.VideoCompositor

internal interface CarScreen {

    val requestsVideoFocus: Boolean

    val forcesTabletLayout: Boolean

    fun getProvidedInsets(geometry: CarGeometry): ScreenInsets?

    fun areas(layout: CarLayout): List<ScreenRect>

    fun onCarDensity(carDensity: Int?) {}

    fun onVideoFocus(isProjected: Boolean) {}

    fun attach(compositor: VideoCompositor, layout: CarLayout)

    fun resize(layout: CarLayout)

    fun detach()
}
