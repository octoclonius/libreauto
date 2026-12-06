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
import io.github.octoclonius.libreauto.projection.trust.PackageChoice

@Composable
fun CustomizationScreen(
    uiState: CustomizationUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenLauncherPicker: () -> Unit,
    onChooseLauncher: (PackageChoice?) -> Unit,
    onCloseLauncherPicker: () -> Unit,
) {
    LifecycleResumeEffect(Unit) {
        onRefresh()
        onPauseOrDispose {}
    }
    PageScaffold(title = stringResource(R.string.customization_title), onBack = onBack) {
        innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding).verticalScroll(rememberScrollState())) {
            CarLauncherRow(
                state = uiState.carLauncher,
                onClick = onOpenLauncherPicker,
                onChoose = onChooseLauncher,
                onDismissPicker = onCloseLauncherPicker,
            )
        }
    }
}
