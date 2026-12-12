package io.github.octoclonius.libreauto.projection.display

import android.graphics.Insets
import android.graphics.Rect
import android.view.Surface
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SystemUiLayout(
    val railSide: RailSide,
    val rail: Rect,
    val railContentInsets: Insets,
    val apps: Rect,
)

data class SystemUiDisplayState(
    val surface: Surface,
    val width: Int,
    val height: Int,
    val densityDpi: Int,
    val layout: SystemUiLayout,
)

class SystemUiDisplay internal constructor() {
    private val _state = MutableStateFlow<SystemUiDisplayState?>(null)
    val state: StateFlow<SystemUiDisplayState?> = _state.asStateFlow()

    val input = DisplayInput()

    @Volatile private var touchableRegions: List<Rect> = emptyList()

    fun setTouchableRegions(regions: List<Rect>) {
        touchableRegions = regions.map(::Rect)
    }

    internal fun takesTouchAt(x: Int, y: Int): Boolean = touchableRegions.any { it.contains(x, y) }

    internal fun onCreated(surface: Surface, layout: CarLayout) {
        _state.value = state(surface, layout)
    }

    internal fun onLayout(surface: Surface, layout: CarLayout) {
        _state.update { if (it?.surface === surface) state(surface, layout) else it }
    }

    internal fun onReleased(surface: Surface) {
        touchableRegions = emptyList()
        _state.update { if (it?.surface === surface) null else it }
    }

    private fun state(surface: Surface, layout: CarLayout) =
        SystemUiDisplayState(
            surface,
            layout.display.width,
            layout.display.height,
            layout.format.density,
            SystemUiLayout(
                layout.railSide,
                layout.rail.toRect(),
                layout.railContentInsets.toInsets(),
                layout.apps.toRect(),
            ),
        )
}

private fun Area.toRect(): Rect = Rect(left, top, right, bottom)
