package io.github.octoclonius.libreauto.phone.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.octoclonius.libreauto.phone.R
import io.github.octoclonius.libreauto.phone.designsystem.component.NavigationRow
import io.github.octoclonius.libreauto.phone.designsystem.component.PageColumn
import io.github.octoclonius.libreauto.phone.designsystem.component.PageScaffold

@Composable
internal fun SettingsScreen(
    onBack: () -> Unit,
    onCustomizationClick: () -> Unit,
    onPermissionsClick: () -> Unit,
    onAboutClick: () -> Unit,
) {
    PageScaffold(title = stringResource(R.string.settings_title), onBack = onBack) { innerPadding ->
        PageColumn(Modifier.padding(innerPadding)) {
            NavigationRow(
                title = stringResource(R.string.customization_title),
                onClick = onCustomizationClick,
            )
            NavigationRow(
                title = stringResource(R.string.permissions_title),
                onClick = onPermissionsClick,
            )
            NavigationRow(title = stringResource(R.string.about_title), onClick = onAboutClick)
        }
    }
}
