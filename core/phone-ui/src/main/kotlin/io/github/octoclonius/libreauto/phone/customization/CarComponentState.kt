package io.github.octoclonius.libreauto.phone.customization

import io.github.octoclonius.libreauto.phone.trust.PackagePicker
import io.github.octoclonius.libreauto.phone.trust.PackagePickerState
import io.github.octoclonius.libreauto.projection.roles.CarComponentRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

internal sealed interface CarComponentUiState {
    data object Loading : CarComponentUiState

    data class Success(
        val holder: CarComponentRepository.Holder<*>?,
        val picker: PackagePicker?,
    ) : CarComponentUiState
}

internal class CarComponentState(scope: CoroutineScope, repository: CarComponentRepository<*>) {
    val picker = PackagePickerState(scope, repository::options, repository::select)

    val uiState: StateFlow<CarComponentUiState> =
        combine(repository.holder, picker.picker, CarComponentUiState::Success)
            .stateIn(scope, SharingStarted.WhileSubscribed(), CarComponentUiState.Loading)
}
