package io.github.octoclonius.libreauto.phone.trust

import io.github.octoclonius.libreauto.projection.trust.PackageChoice
import io.github.octoclonius.libreauto.projection.trust.PackageOption
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class PackageSelectorUiState<out T>(
    val selection: PackageSelection<T> = PackageSelection.Loading,
    val picker: PackagePicker? = null,
)

internal sealed interface PackageSelection<out T> {
    data object Loading : PackageSelection<Nothing>

    data object None : PackageSelection<Nothing>

    data class Selected<T>(val choice: PackageChoice, val state: T) : PackageSelection<T>
}

internal class PackageSelector<T>(
    private val scope: CoroutineScope,
    private val choice: Flow<PackageChoice?>,
    private val options: suspend () -> List<PackageOption>,
    private val select: suspend (PackageChoice?) -> Unit,
    private val loading: T,
    private val resolve: suspend (PackageChoice) -> T,
) {
    private val _uiState = MutableStateFlow(PackageSelectorUiState<T>())
    val uiState: StateFlow<PackageSelectorUiState<T>> = _uiState.asStateFlow()

    private var checkJob: Job? = null
    private var pickerJob: Job? = null

    fun follow() {
        scope.launch { choice.collect { chosen -> startCheck { check(chosen) } } }
    }

    fun refresh(onRefreshed: () -> Unit = {}) {
        startCheck {
            check(choice.first())
            onRefreshed()
        }
    }

    fun openPicker() {
        if (_uiState.value.picker != null) return
        showPicker(PackagePicker.Loading)
        pickerJob = scope.launch { showPicker(PackagePicker.Success(options())) }
    }

    fun closePicker() {
        pickerJob?.cancel()
        showPicker(null)
    }

    fun choose(chosen: PackageChoice?) {
        closePicker()
        scope.launch { select(chosen) }
    }

    private fun startCheck(check: suspend () -> Unit) {
        checkJob?.cancel()
        checkJob = scope.launch { check() }
    }

    private suspend fun check(chosen: PackageChoice?) {
        if (chosen == null) {
            showSelection(PackageSelection.None)
            return
        }
        val shown = _uiState.value.selection as? PackageSelection.Selected
        showSelection(shown?.takeIf { it.choice == chosen } ?: selected(chosen, loading))
        showSelection(selected(chosen, resolve(chosen)))
    }

    private fun selected(chosen: PackageChoice, state: T) = PackageSelection.Selected(chosen, state)

    private fun showSelection(selection: PackageSelection<T>) {
        _uiState.update { it.copy(selection = selection) }
    }

    private fun showPicker(picker: PackagePicker?) {
        _uiState.update { it.copy(picker = picker) }
    }
}
