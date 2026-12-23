package io.github.octoclonius.libreauto.projection.display

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class ClusterVideoFocus {
    private val _isProjected = MutableStateFlow(false)
    val isProjected: StateFlow<Boolean> = _isProjected.asStateFlow()

    fun onVideoFocus(isProjected: Boolean) {
        _isProjected.value = isProjected
    }
}
