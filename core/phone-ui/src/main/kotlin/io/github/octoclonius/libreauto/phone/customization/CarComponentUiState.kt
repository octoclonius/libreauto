package io.github.octoclonius.libreauto.phone.customization

import android.content.ComponentName
import io.github.octoclonius.libreauto.phone.trust.PackagePicker
import io.github.octoclonius.libreauto.projection.roles.CarComponentError
import io.github.octoclonius.libreauto.projection.trust.PackageChoice

data class CarComponentUiState(
    val selection: Selection = Selection.Loading,
    val picker: PackagePicker? = null,
) {
    sealed interface Selection {
        data object Loading : Selection

        data object None : Selection

        data class Selected(val choice: PackageChoice, val component: ComponentState) : Selection
    }

    sealed interface ComponentState {
        data object Loading : ComponentState

        data class Success(val name: String, val settings: ComponentName?) : ComponentState

        data class Error(val error: CarComponentError) : ComponentState
    }
}
