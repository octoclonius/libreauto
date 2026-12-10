package io.github.octoclonius.libreauto.projection

import io.github.octoclonius.libreauto.car.api.CarStatusBar

sealed interface CarConnectionState {
    data object Disconnected : CarConnectionState

    data object Connecting : CarConnectionState

    data class Connected(val car: CarInfo) : CarConnectionState

    data object Failed : CarConnectionState
}

data class CarInfo(val name: String?, val isDriverOnRight: Boolean, val statusBar: CarStatusBar)
