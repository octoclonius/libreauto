package io.github.octoclonius.libreauto.phone.customization

import android.content.ComponentName
import io.github.octoclonius.libreauto.projection.roles.CarComponentError

internal sealed interface CarComponentState {
    data object Loading : CarComponentState

    data class Success(val name: String, val settings: ComponentName?) : CarComponentState

    data class Error(val error: CarComponentError) : CarComponentState
}
