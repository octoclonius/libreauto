package io.github.octoclonius.libreauto.phone.customization

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.octoclonius.libreauto.phone.trust.PackageSelector
import io.github.octoclonius.libreauto.phone.trust.PackageSelectorUiState
import io.github.octoclonius.libreauto.projection.projectionContainer
import io.github.octoclonius.libreauto.projection.roles.CarComponentRepository
import io.github.octoclonius.libreauto.projection.roles.CarLauncherRepository
import io.github.octoclonius.libreauto.projection.roles.CarSystemUiRepository
import io.github.octoclonius.libreauto.projection.trust.PackageChoice
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

internal data class CustomizationUiState(
    val carLauncher: PackageSelectorUiState<CarComponentState> = PackageSelectorUiState(),
    val carSystemUi: PackageSelectorUiState<CarComponentState> = PackageSelectorUiState(),
)

internal class CustomizationViewModel(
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

    val carLauncher = selector(launchers)
    val carSystemUi = selector(systemUis)

    val uiState: StateFlow<CustomizationUiState> =
        combine(carLauncher.uiState, carSystemUi.uiState, ::CustomizationUiState)
            .stateIn(viewModelScope, SharingStarted.Eagerly, CustomizationUiState())

    fun refresh() {
        carLauncher.refresh()
        carSystemUi.refresh()
    }

    private fun selector(
        repository: CarComponentRepository<*>
    ): PackageSelector<CarComponentState> =
        PackageSelector(
                viewModelScope,
                repository.choice,
                repository::options,
                repository::select,
                CarComponentState.Loading,
            ) {
                carComponentState(repository, it)
            }
            .also { it.follow() }
}

private suspend fun carComponentState(
    repository: CarComponentRepository<*>,
    choice: PackageChoice,
): CarComponentState =
    when (val result = repository.resolve(choice)) {
        is CarComponentRepository.ResolveResult.Success ->
            CarComponentState.Success(result.name, result.settings)
        is CarComponentRepository.ResolveResult.Error -> CarComponentState.Error(result.error)
    }
