package io.github.octoclonius.libreauto.phone.customization

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.octoclonius.libreauto.phone.R
import io.github.octoclonius.libreauto.phone.designsystem.component.PageColumn
import io.github.octoclonius.libreauto.phone.designsystem.component.PageScaffold

@Composable
internal fun CustomizationScreen(
    carLauncher: CarComponentState,
    carSystemUi: CarComponentState,
    onBack: () -> Unit,
) {
    PageScaffold(title = stringResource(R.string.customization_title), onBack = onBack) {
        innerPadding ->
        PageColumn(Modifier.padding(innerPadding)) {
            CarComponentRow(
                title = stringResource(R.string.car_launcher_title),
                warning = stringResource(R.string.car_launcher_warning),
                component = carLauncher,
            )
            CarComponentRow(
                title = stringResource(R.string.car_system_ui_title),
                warning = stringResource(R.string.car_system_ui_warning),
                component = carSystemUi,
            )
        }
    }
}
