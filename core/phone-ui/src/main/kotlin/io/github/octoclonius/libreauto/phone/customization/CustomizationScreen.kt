package io.github.octoclonius.libreauto.phone.customization

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.octoclonius.libreauto.phone.R
import io.github.octoclonius.libreauto.phone.designsystem.component.PageScaffold
import io.github.octoclonius.libreauto.phone.trust.PackageSelector

@Composable
fun CustomizationScreen(
    uiState: CustomizationUiState,
    carLauncher: PackageSelector<CarComponentState>,
    carSystemUi: PackageSelector<CarComponentState>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
) {
    LifecycleResumeEffect(Unit) {
        onRefresh()
        onPauseOrDispose {}
    }
    PageScaffold(title = stringResource(R.string.customization_title), onBack = onBack) {
        innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState())) {
            CarComponentRow(
                title = stringResource(R.string.car_launcher_title),
                warning = stringResource(R.string.car_launcher_warning),
                invalid = stringResource(R.string.car_launcher_invalid),
                state = uiState.carLauncher,
                onClick = carLauncher::openPicker,
                onChoose = carLauncher::choose,
                onDismissPicker = carLauncher::closePicker,
            )
            CarComponentRow(
                title = stringResource(R.string.car_system_ui_title),
                warning = stringResource(R.string.car_system_ui_warning),
                invalid = stringResource(R.string.car_system_ui_invalid),
                state = uiState.carSystemUi,
                onClick = carSystemUi::openPicker,
                onChoose = carSystemUi::choose,
                onDismissPicker = carSystemUi::closePicker,
            )
        }
    }
}
