package io.github.octoclonius.libreauto.phone.customization

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.octoclonius.libreauto.phone.R
import io.github.octoclonius.libreauto.phone.customization.CarLauncherUiState.LauncherState
import io.github.octoclonius.libreauto.phone.customization.CarLauncherUiState.Selection
import io.github.octoclonius.libreauto.phone.designsystem.component.StatusRow
import io.github.octoclonius.libreauto.phone.trust.PackagePickerDialog
import io.github.octoclonius.libreauto.projection.roles.CarLauncherError
import io.github.octoclonius.libreauto.projection.trust.PackageChoice

@Composable
fun CarLauncherRow(
    state: CarLauncherUiState,
    onClick: () -> Unit,
    onChoose: (PackageChoice?) -> Unit,
    onDismissPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selection = state.selection
    StatusRow(
        title = stringResource(R.string.car_launcher_title),
        status =
            when (selection) {
                Selection.Loading -> stringResource(R.string.car_launcher_loading)
                Selection.None -> stringResource(R.string.car_launcher_not_selected)
                is Selection.Selected ->
                    when (val launcher = selection.launcher) {
                        LauncherState.Loading -> stringResource(R.string.car_launcher_checking)
                        is LauncherState.Success -> launcher.name
                        is LauncherState.Error -> stringResource(launcher.error.text())
                    }
            },
        onClick = onClick,
        modifier = modifier,
        enabled = selection != Selection.Loading && state.picker == null,
    )

    state.picker?.let { picker ->
        PackagePickerDialog(
            title = stringResource(R.string.car_launcher_title),
            picker = picker,
            isNoneSelected = selection == Selection.None,
            onChoose = onChoose,
            onDismiss = onDismissPicker,
            warning = stringResource(R.string.car_launcher_warning),
        )
    }
}

@StringRes
private fun CarLauncherError.text(): Int =
    when (this) {
        CarLauncherError.NOT_INSTALLED -> R.string.car_launcher_not_installed
        CarLauncherError.SIGNED_WITH_ANOTHER_KEY -> R.string.car_launcher_signed_with_another_key
        CarLauncherError.INVALID -> R.string.car_launcher_invalid
    }
