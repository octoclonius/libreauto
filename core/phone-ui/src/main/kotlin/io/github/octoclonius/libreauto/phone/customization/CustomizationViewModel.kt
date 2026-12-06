package io.github.octoclonius.libreauto.phone.customization

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.octoclonius.libreauto.phone.customization.CarLauncherUiState.LauncherState
import io.github.octoclonius.libreauto.phone.customization.CarLauncherUiState.Selection
import io.github.octoclonius.libreauto.phone.trust.loadPackagePicker
import io.github.octoclonius.libreauto.projection.projectionContainer
import io.github.octoclonius.libreauto.projection.roles.CarLauncherRepository
import io.github.octoclonius.libreauto.projection.trust.PackageChoice
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CustomizationUiState(val carLauncher: CarLauncherUiState = CarLauncherUiState())

class CustomizationViewModel(private val launchers: CarLauncherRepository) : ViewModel() {

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                CustomizationViewModel(
                    checkNotNull(this[APPLICATION_KEY]).projectionContainer.carLauncherRepository
                )
            }
        }
    }

    private val _uiState = MutableStateFlow(CustomizationUiState())
    val uiState: StateFlow<CustomizationUiState> = _uiState.asStateFlow()

    private var launcherCheckJob: Job? = null
    private var launcherPickerJob: Job? = null

    init {
        viewModelScope.launch { launchers.selectedPackageChanges.collect { checkLauncher() } }
    }

    fun refresh() {
        checkLauncher()
    }

    fun openLauncherPicker() {
        if (_uiState.value.carLauncher.picker != null) return
        launcherPickerJob =
            viewModelScope.loadPackagePicker(launchers::options) { picker ->
                updateCarLauncher { it.copy(picker = picker) }
            }
    }

    fun closeLauncherPicker() {
        launcherPickerJob?.cancel()
        updateCarLauncher { it.copy(picker = null) }
    }

    fun chooseLauncher(choice: PackageChoice?) {
        closeLauncherPicker()
        viewModelScope.launch {
            launchers.select(choice)
            checkLauncher()
        }
    }

    private fun checkLauncher() {
        launcherCheckJob?.cancel()
        launcherCheckJob = viewModelScope.launch {
            val choice = launchers.selection.first()
            if (choice == null) {
                updateSelection(Selection.None)
            } else {
                val shown = _uiState.value.carLauncher.selection
                val launcher =
                    (shown as? Selection.Selected)?.takeIf { it.choice == choice }?.launcher
                updateSelection(Selection.Selected(choice, launcher ?: LauncherState.Loading))
                val resolved =
                    when (val result = launchers.resolve(choice)) {
                        is CarLauncherRepository.ResolveResult.Success ->
                            LauncherState.Success(result.launcher.name)
                        is CarLauncherRepository.ResolveResult.Error ->
                            LauncherState.Error(result.error)
                    }
                updateSelection(Selection.Selected(choice, resolved))
            }
        }
    }

    private fun updateSelection(selection: Selection) {
        updateCarLauncher { it.copy(selection = selection) }
    }

    private fun updateCarLauncher(transform: (CarLauncherUiState) -> CarLauncherUiState) {
        _uiState.update { it.copy(carLauncher = transform(it.carLauncher)) }
    }
}
