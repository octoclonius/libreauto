package io.github.octoclonius.libreauto.phone.trust

import io.github.octoclonius.libreauto.projection.trust.PackageChoice
import io.github.octoclonius.libreauto.projection.trust.PackageOption
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal class PackagePickerState(
    private val scope: CoroutineScope,
    private val options: suspend () -> List<PackageOption>,
    private val select: suspend (PackageChoice?) -> Unit,
) {
    private val _picker = MutableStateFlow<PackagePicker?>(null)
    val picker: StateFlow<PackagePicker?> = _picker.asStateFlow()

    private var optionsJob: Job? = null

    fun open() {
        if (picker.value != null) return
        _picker.value = PackagePicker.Loading
        optionsJob = scope.launch { _picker.value = PackagePicker.Success(options()) }
    }

    fun close() {
        optionsJob?.cancel()
        _picker.value = null
    }

    fun choose(choice: PackageChoice?) {
        if (picker.value == null) return
        close()
        scope.launch { select(choice) }
    }
}
