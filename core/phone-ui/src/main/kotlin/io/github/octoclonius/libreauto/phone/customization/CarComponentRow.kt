package io.github.octoclonius.libreauto.phone.customization

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.octoclonius.libreauto.phone.R
import io.github.octoclonius.libreauto.phone.customization.CarComponentUiState.ComponentState
import io.github.octoclonius.libreauto.phone.customization.CarComponentUiState.Selection
import io.github.octoclonius.libreauto.phone.designsystem.component.StatusRow
import io.github.octoclonius.libreauto.phone.trust.PackagePickerDialog
import io.github.octoclonius.libreauto.projection.roles.CarComponentError
import io.github.octoclonius.libreauto.projection.trust.PackageChoice

@Composable
fun CarComponentRow(
    title: String,
    warning: String,
    invalid: String,
    state: CarComponentUiState,
    onClick: () -> Unit,
    onChoose: (PackageChoice?) -> Unit,
    onDismissPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val selection = state.selection
    StatusRow(
        title = title,
        status =
            when (selection) {
                Selection.Loading -> stringResource(R.string.car_component_loading)
                Selection.None -> stringResource(R.string.car_component_not_selected)
                is Selection.Selected ->
                    when (val component = selection.component) {
                        ComponentState.Loading -> stringResource(R.string.car_component_checking)
                        is ComponentState.Success -> component.name
                        is ComponentState.Error ->
                            when (component.error) {
                                CarComponentError.NOT_INSTALLED ->
                                    stringResource(R.string.car_component_not_installed)
                                CarComponentError.SIGNED_WITH_ANOTHER_KEY ->
                                    stringResource(R.string.car_component_signed_with_another_key)
                                CarComponentError.INVALID -> invalid
                            }
                    }
            },
        onClick = onClick,
        modifier = modifier,
        enabled = selection != Selection.Loading && state.picker == null,
    )

    state.picker?.let { picker ->
        PackagePickerDialog(
            title = title,
            picker = picker,
            isNoneSelected = selection == Selection.None,
            onChoose = onChoose,
            onDismiss = onDismissPicker,
            warning = warning,
        )
    }
}
