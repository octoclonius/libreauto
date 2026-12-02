package io.github.octoclonius.libreauto.projection.display

import android.graphics.Insets
import io.github.octoclonius.libreauto.protocol.media.CarInsets
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class RailDisplayState(val id: Int, val side: RailSide, val contentInsets: Insets)

class RailDisplay internal constructor() {
    private val _state = MutableStateFlow<RailDisplayState?>(null)
    val state: StateFlow<RailDisplayState?> = _state.asStateFlow()

    val input = DisplayInput()

    internal fun onCreated(id: Int, side: RailSide, contentInsets: CarInsets) {
        _state.value = RailDisplayState(id, side, contentInsets.toInsets())
    }

    internal fun onReleased(id: Int) {
        _state.update { if (it?.id == id) null else it }
    }
}
