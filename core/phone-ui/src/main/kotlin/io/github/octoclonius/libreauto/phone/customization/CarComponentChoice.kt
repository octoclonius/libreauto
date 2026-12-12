package io.github.octoclonius.libreauto.phone.customization

import io.github.octoclonius.libreauto.phone.customization.CarComponentUiState.ComponentState
import io.github.octoclonius.libreauto.phone.customization.CarComponentUiState.Selection
import io.github.octoclonius.libreauto.phone.trust.loadPackagePicker
import io.github.octoclonius.libreauto.projection.roles.CarComponentRepository
import io.github.octoclonius.libreauto.projection.trust.PackageChoice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CarComponentChoice(
    private val repository: CarComponentRepository<*>,
    private val scope: CoroutineScope,
) {
    private val _uiState = MutableStateFlow(CarComponentUiState())
    val uiState: StateFlow<CarComponentUiState> = _uiState.asStateFlow()

    private var checkJob: Job? = null
    private var pickerJob: Job? = null

    init {
        scope.launch { repository.selectedPackageChanges.collect { check() } }
    }

    fun refresh() {
        check()
    }

    fun openPicker() {
        if (_uiState.value.picker != null) return
        pickerJob =
            scope.loadPackagePicker(repository::options) { picker ->
                _uiState.update { it.copy(picker = picker) }
            }
    }

    fun closePicker() {
        pickerJob?.cancel()
        _uiState.update { it.copy(picker = null) }
    }

    fun choose(choice: PackageChoice?) {
        closePicker()
        scope.launch {
            repository.select(choice)
            check()
        }
    }

    private fun check() {
        checkJob?.cancel()
        checkJob = scope.launch {
            val choice = repository.selection.first()
            if (choice == null) {
                updateSelection(Selection.None)
                return@launch
            }
            val shown = _uiState.value.selection
            val component =
                (shown as? Selection.Selected)?.takeIf { it.choice == choice }?.component
            updateSelection(Selection.Selected(choice, component ?: ComponentState.Loading))
            val resolved =
                when (val result = repository.resolve(choice)) {
                    is CarComponentRepository.ResolveResult.Success ->
                        ComponentState.Success(result.name, result.settings)
                    is CarComponentRepository.ResolveResult.Error ->
                        ComponentState.Error(result.error)
                }
            updateSelection(Selection.Selected(choice, resolved))
        }
    }

    private fun updateSelection(selection: Selection) {
        _uiState.update { it.copy(selection = selection) }
    }
}
