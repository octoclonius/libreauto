package io.github.octoclonius.libreauto.launcher

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class CarDensityRepository {
    private val _carDensity = MutableStateFlow<Int?>(null)
    val carDensity: StateFlow<Int?> = _carDensity.asStateFlow()

    internal fun onCarDensityChanged(densityDpi: Int) {
        _carDensity.value = densityDpi
    }
}
