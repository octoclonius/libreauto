package io.github.octoclonius.libreauto.phone.customization

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.octoclonius.libreauto.phone.R
import io.github.octoclonius.libreauto.phone.designsystem.component.StatusRow
import io.github.octoclonius.libreauto.phone.trust.PackagePickerDialog

private const val TAG = "CarComponentRow"

@Composable
internal fun CarComponentRow(title: String, warning: String, component: CarComponentState) {
    val uiState by component.uiState.collectAsStateWithLifecycle()
    val loaded = uiState as? CarComponentUiState.Success
    StatusRow(
        title = title,
        status =
            if (loaded == null) stringResource(R.string.car_component_loading)
            else
                loaded.holder?.let { outdatedMessage(it) ?: it.name }
                    ?: stringResource(R.string.car_component_not_selected),
        onClick = component.picker::open,
        enabled = loaded != null && loaded.picker == null,
        trailingContent =
            loaded?.holder?.settings?.let { settings -> { SettingsButton(settings) } },
    )

    loaded?.picker?.let { picker ->
        PackagePickerDialog(
            title = title,
            picker = picker,
            onChoose = component.picker::choose,
            onDismiss = component.picker::close,
            warning = warning,
        )
    }
}

@Composable
private fun SettingsButton(settings: ComponentName) {
    val context = LocalContext.current
    IconButton(onClick = { context.startSettings(settings) }) {
        Icon(
            painterResource(R.drawable.ic_settings),
            contentDescription = stringResource(R.string.settings_title),
        )
    }
}

private fun Context.startSettings(settings: ComponentName) {
    try {
        startActivity(Intent(Intent.ACTION_APPLICATION_PREFERENCES).setComponent(settings))
    } catch (e: RuntimeException) {
        if (e !is ActivityNotFoundException && e !is SecurityException) throw e
        Log.w(TAG, "Can't open the settings of $settings", e)
    }
}
