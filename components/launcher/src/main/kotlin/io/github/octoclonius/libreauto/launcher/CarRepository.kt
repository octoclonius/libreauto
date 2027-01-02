package io.github.octoclonius.libreauto.launcher

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class CarRepository {
    private val _density = MutableStateFlow<Int?>(null)
    val density: StateFlow<Int?> = _density.asStateFlow()

    private val _hasNativeUiAffordance = MutableStateFlow(false)
    val hasNativeUiAffordance: StateFlow<Boolean> = _hasNativeUiAffordance.asStateFlow()

    fun onDensityChanged(densityDpi: Int) {
        _density.value = densityDpi
    }

    fun onNativeUiAffordanceChanged(hasNativeUiAffordance: Boolean) {
        _hasNativeUiAffordance.value = hasNativeUiAffordance
    }
}
