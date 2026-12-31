package io.github.octoclonius.libreauto.phone.customization

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.octoclonius.libreauto.phone.R
import io.github.octoclonius.libreauto.phone.designsystem.component.StatusRow
import io.github.octoclonius.libreauto.phone.trust.PackagePickerDialog
import io.github.octoclonius.libreauto.phone.trust.SettingsButton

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
