package io.github.octoclonius.libreauto.phone.connection

import io.github.octoclonius.libreauto.projection.CarConnectionState
import io.github.octoclonius.libreauto.projection.roles.CarComponentRepository

internal data class CarUiState(
    val connection: CarConnectionState = CarConnectionState.Disconnected,
    val components: List<CarComponentRepository.Holder<*>> = emptyList(),
)
