package io.github.octoclonius.libreauto.phone.customization

import io.github.octoclonius.libreauto.phone.trust.PackagePicker
import io.github.octoclonius.libreauto.projection.roles.CarLauncherError
import io.github.octoclonius.libreauto.projection.trust.PackageChoice

data class CarLauncherUiState(
    val selection: Selection = Selection.Loading,
    val picker: PackagePicker? = null,
) {
    sealed interface Selection {
        data object Loading : Selection

        data object None : Selection

        data class Selected(val choice: PackageChoice, val launcher: LauncherState) : Selection
    }

    sealed interface LauncherState {
        data object Loading : LauncherState

        data class Success(val name: String) : LauncherState

        data class Error(val error: CarLauncherError) : LauncherState
    }
}
