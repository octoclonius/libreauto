package io.github.octoclonius.libreauto.phone.customization

import android.content.ComponentName

internal sealed interface CarComponentState {
    data object Loading : CarComponentState

    data class Success(val name: String, val settings: ComponentName?) : CarComponentState
}
