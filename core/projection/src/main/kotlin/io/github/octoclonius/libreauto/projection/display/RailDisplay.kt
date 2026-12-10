package io.github.octoclonius.libreauto.projection.display

import android.graphics.Insets
import android.view.Surface
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class RailDisplayState(
    val surface: Surface,
    val width: Int,
    val height: Int,
    val densityDpi: Int,
    val side: RailSide,
    val contentInsets: Insets,
)

class RailDisplay internal constructor() {
    private val _state = MutableStateFlow<RailDisplayState?>(null)
    val state: StateFlow<RailDisplayState?> = _state.asStateFlow()

    val input = DisplayInput()

    internal fun onCreated(surface: Surface, layout: CarLayout) {
        _state.value = state(surface, layout)
    }

    internal fun onLayout(surface: Surface, layout: CarLayout) {
        _state.update { if (it?.surface === surface) state(surface, layout) else it }
    }

    internal fun onReleased(surface: Surface) {
        _state.update { if (it?.surface === surface) null else it }
    }

    private fun state(surface: Surface, layout: CarLayout) =
        RailDisplayState(
            surface,
            layout.rail.width,
            layout.rail.height,
            layout.format.density,
            layout.railSide,
            layout.railContentInsets.toInsets(),
        )
}
