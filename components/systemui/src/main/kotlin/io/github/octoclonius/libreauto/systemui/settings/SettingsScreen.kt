package io.github.octoclonius.libreauto.systemui.settings

import android.Manifest
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.octoclonius.libreauto.phone.designsystem.component.PageScaffold
import io.github.octoclonius.libreauto.phone.designsystem.component.PermissionRow
import io.github.octoclonius.libreauto.phone.designsystem.component.RuntimePermissionRow
import io.github.octoclonius.libreauto.systemui.R
import io.github.octoclonius.libreauto.systemui.isGranted
import io.github.octoclonius.libreauto.systemui.systemUiContainer

internal data class SettingsUiState(
    val isNotificationAccessAllowed: Boolean,
    val isNearbyDevicesAllowed: Boolean,
    val isContactsAllowed: Boolean,
    val isPhoneAllowed: Boolean,
)

@Composable
internal fun SettingsScreen() {
    val context = LocalContext.current
    val listener = context.systemUiContainer.notificationRepository.notificationListener
    var uiState by remember { mutableStateOf(settingsUiState(context, listener)) }
    val refresh = { uiState = settingsUiState(context, listener) }
    LifecycleResumeEffect(Unit) {
        refresh()
        onPauseOrDispose {}
    }
    PageScaffold(title = stringResource(R.string.app_name), onBack = null) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState())) {
            PermissionRow(
                title = stringResource(R.string.notification_access_title),
                summary = stringResource(R.string.notification_access_summary),
                isAllowed = uiState.isNotificationAccessAllowed,
                onClick = { context.startActivity(notificationAccessPage(listener)) },
            )
            RuntimePermissionRow(
                permission = Manifest.permission.BLUETOOTH_CONNECT,
                title = stringResource(R.string.nearby_devices_title),
                summary = stringResource(R.string.nearby_devices_summary),
                isAllowed = uiState.isNearbyDevicesAllowed,
                onResult = refresh,
            )
            RuntimePermissionRow(
                permission = Manifest.permission.READ_CONTACTS,
                title = stringResource(R.string.contacts_title),
                summary = stringResource(R.string.contacts_summary),
                isAllowed = uiState.isContactsAllowed,
                onResult = refresh,
            )
            RuntimePermissionRow(
                permission = Manifest.permission.READ_PHONE_STATE,
                title = stringResource(R.string.phone_title),
                summary = stringResource(R.string.phone_summary),
                isAllowed = uiState.isPhoneAllowed,
                onResult = refresh,
            )
        }
    }
}

private fun settingsUiState(context: Context, listener: ComponentName): SettingsUiState =
    SettingsUiState(
        isNotificationAccessAllowed =
            context
                .getSystemService(NotificationManager::class.java)
                .isNotificationListenerAccessGranted(listener),
        isNearbyDevicesAllowed = context.isGranted(Manifest.permission.BLUETOOTH_CONNECT),
        isContactsAllowed = context.isGranted(Manifest.permission.READ_CONTACTS),
        isPhoneAllowed = context.isGranted(Manifest.permission.READ_PHONE_STATE),
    )

private fun notificationAccessPage(listener: ComponentName): Intent =
    Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
        .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, listener.flattenToString())
