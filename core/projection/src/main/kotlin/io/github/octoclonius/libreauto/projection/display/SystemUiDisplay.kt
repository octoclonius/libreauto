package io.github.octoclonius.libreauto.projection.display

import android.view.Surface
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.car.api.contains
import io.github.octoclonius.libreauto.car.api.height
import io.github.octoclonius.libreauto.car.api.width
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

internal data class SystemUiDisplayState(
    val surface: Surface,
    val width: Int,
    val height: Int,
    val densityDpi: Int,
    val geometry: CarGeometry,
    val apps: ScreenRect,
)

internal class SystemUiDisplay {
    private val _state = MutableStateFlow<SystemUiDisplayState?>(null)
    val state: StateFlow<SystemUiDisplayState?> = _state.asStateFlow()

    @Volatile private var touchableRegions: List<ScreenRect> = emptyList()

    @Volatile private var onClearPicture: (() -> Unit)? = null

    fun setTouchableRegions(regions: List<ScreenRect>) {
        touchableRegions = regions
    }

    fun takesTouchAt(x: Int, y: Int): Boolean = touchableRegions.any { it.contains(x, y) }

    fun clearPicture() {
        onClearPicture?.invoke()
    }

    fun onCreated(surface: Surface, layout: CarLayout, onClearPicture: () -> Unit) {
        this.onClearPicture = onClearPicture
        _state.value = state(surface, layout)
    }

    fun onLayout(surface: Surface, layout: CarLayout) {
        _state.update { if (it?.surface === surface) state(surface, layout) else it }
    }

    fun onReleased(surface: Surface) {
        touchableRegions = emptyList()
        onClearPicture = null
        _state.update { if (it?.surface === surface) null else it }
    }

    private fun state(surface: Surface, layout: CarLayout) =
        SystemUiDisplayState(
            surface,
            layout.systemUi.width,
            layout.systemUi.height,
            layout.format.density,
            layout.geometry,
            layout.apps,
        )
}
