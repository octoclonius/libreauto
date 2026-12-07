package io.github.octoclonius.libreauto.phone.customization

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.octoclonius.libreauto.projection.projectionContainer
import io.github.octoclonius.libreauto.projection.roles.CarLauncherRepository
import io.github.octoclonius.libreauto.projection.roles.CarSystemUiRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class CustomizationUiState(
    val carLauncher: CarComponentUiState = CarComponentUiState(),
    val carSystemUi: CarComponentUiState = CarComponentUiState(),
)

class CustomizationViewModel(
    launchers: CarLauncherRepository,
    systemUis: CarSystemUiRepository,
) : ViewModel() {

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = checkNotNull(this[APPLICATION_KEY]).projectionContainer
                CustomizationViewModel(
                    container.carLauncherRepository,
                    container.carSystemUiRepository,
                )
            }
        }
    }

    val carLauncher = CarComponentChoice(launchers, viewModelScope)
    val carSystemUi = CarComponentChoice(systemUis, viewModelScope)

    val uiState: StateFlow<CustomizationUiState> =
        combine(carLauncher.uiState, carSystemUi.uiState, ::CustomizationUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, CustomizationUiState())

    fun refresh() {
        carLauncher.refresh()
        carSystemUi.refresh()
    }
}
