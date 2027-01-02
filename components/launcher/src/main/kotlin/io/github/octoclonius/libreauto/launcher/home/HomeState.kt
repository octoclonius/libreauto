package io.github.octoclonius.libreauto.launcher.home

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

internal class HomeState {
    private val _isAllAppsOpen = MutableStateFlow(false)
    val isAllAppsOpen: StateFlow<Boolean> = _isAllAppsOpen.asStateFlow()

    private val _firstPageRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val firstPageRequests: SharedFlow<Unit> = _firstPageRequests.asSharedFlow()

    private val _exits = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val exits: SharedFlow<Unit> = _exits.asSharedFlow()

    fun exit() {
        closeAllApps()
        _exits.tryEmit(Unit)
    }

    fun showFirstPage() {
        _firstPageRequests.tryEmit(Unit)
    }

    fun openAllApps() {
        _isAllAppsOpen.value = true
    }

    fun closeAllApps() {
        _isAllAppsOpen.value = false
    }
}
