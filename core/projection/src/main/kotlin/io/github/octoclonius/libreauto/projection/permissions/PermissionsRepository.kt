package io.github.octoclonius.libreauto.projection.permissions

import android.Manifest
import android.content.Context
import android.util.Log
import io.github.octoclonius.libreauto.permissions.isGranted
import io.github.octoclonius.libreauto.permissions.permissionTriggers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn

data class PermissionsState(
    val isNearbyDevicesAllowed: Boolean,
    val isContactsAllowed: Boolean,
    val isPhoneAllowed: Boolean,
)

class PermissionsRepository(private val context: Context, externalScope: CoroutineScope) {

    companion object {
        private const val TAG = "PermissionsRepository"
    }

    val state: StateFlow<PermissionsState> =
        permissionTriggers(
                context,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.READ_PHONE_STATE,
            )
            .map { read() }
            .distinctUntilChanged()
            .onEach { Log.i(TAG, "LibreAuto's permissions: $it") }
            .stateIn(externalScope, SharingStarted.Eagerly, read())

    private fun read(): PermissionsState =
        PermissionsState(
            isNearbyDevicesAllowed = context.isGranted(Manifest.permission.BLUETOOTH_CONNECT),
            isContactsAllowed = context.isGranted(Manifest.permission.READ_CONTACTS),
            isPhoneAllowed = context.isGranted(Manifest.permission.READ_PHONE_STATE),
        )
}
