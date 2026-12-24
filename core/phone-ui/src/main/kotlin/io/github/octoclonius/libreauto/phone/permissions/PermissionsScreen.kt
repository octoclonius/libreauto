package io.github.octoclonius.libreauto.phone.permissions

import android.Manifest
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.github.octoclonius.libreauto.phone.R
import io.github.octoclonius.libreauto.phone.designsystem.component.PageColumn
import io.github.octoclonius.libreauto.phone.designsystem.component.PageScaffold
import io.github.octoclonius.libreauto.phone.designsystem.component.RuntimePermissionRow
import io.github.octoclonius.libreauto.projection.permissions.PermissionsState

@Composable
internal fun PermissionsScreen(
    uiState: PermissionsState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onRefresh() }
    PageScaffold(title = stringResource(R.string.permissions_title), onBack = onBack) { innerPadding
        ->
        PageColumn(Modifier.padding(innerPadding)) {
            RuntimePermissionRow(
                permission = Manifest.permission.BLUETOOTH_CONNECT,
                title = stringResource(R.string.nearby_devices_title),
                summary = stringResource(R.string.nearby_devices_summary),
                isAllowed = uiState.isNearbyDevicesAllowed,
                onResult = onRefresh,
            )
            RuntimePermissionRow(
                permission = Manifest.permission.READ_CONTACTS,
                title = stringResource(R.string.contacts_title),
                summary = stringResource(R.string.contacts_summary),
                isAllowed = uiState.isContactsAllowed,
                onResult = onRefresh,
            )
            RuntimePermissionRow(
                permission = Manifest.permission.READ_PHONE_STATE,
                title = stringResource(R.string.phone_title),
                summary = stringResource(R.string.phone_summary),
                isAllowed = uiState.isPhoneAllowed,
                onResult = onRefresh,
            )
        }
    }
}
