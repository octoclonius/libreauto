package io.github.octoclonius.libreauto.projection.permissions

import android.Manifest
import android.content.Context
import android.util.Log
import io.github.octoclonius.libreauto.projection.CarSessionHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

data class PermissionsState(
    val isNearbyDevicesAllowed: Boolean,
    val isContactsAllowed: Boolean,
    val isPhoneAllowed: Boolean,
)

class PermissionsRepository(
    context: Context,
    private val carSessionHolder: CarSessionHolder,
    private val externalScope: CoroutineScope,
) {

    private companion object {
        const val TAG = "PermissionsRepository"
    }

    private val context = context.applicationContext

    private val _state = MutableStateFlow(read())
    val state: StateFlow<PermissionsState> = _state.asStateFlow()

    fun start() {
        externalScope.launch {
            carSessionHolder.session
                .map { it != null }
                .distinctUntilChanged()
                .filter { it }
                .collect { refresh() }
        }
    }

    fun refresh() {
        val next = read()
        if (next == _state.value) return
        Log.i(TAG, "LibreAuto's permissions: $next")
        _state.value = next
    }

    private fun read(): PermissionsState =
        PermissionsState(
            isNearbyDevicesAllowed = context.isGranted(Manifest.permission.BLUETOOTH_CONNECT),
            isContactsAllowed = context.isGranted(Manifest.permission.READ_CONTACTS),
            isPhoneAllowed = context.isGranted(Manifest.permission.READ_PHONE_STATE),
        )
}
