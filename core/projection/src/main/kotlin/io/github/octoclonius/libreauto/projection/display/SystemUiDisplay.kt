package io.github.octoclonius.libreauto.projection.display

import android.view.Surface
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

internal data class SystemUiDisplayState(
    val surface: Surface,
    val layout: CarLayout,
    val clearPicture: () -> Unit,
)

internal data class InsetsRequest(val id: Int, val geometry: CarGeometry)

internal data class ProvidedInsets(val requestId: Int, val insets: ScreenInsets)

internal class SystemUiDisplay {
    private val _state = MutableStateFlow<SystemUiDisplayState?>(null)
    val state: StateFlow<SystemUiDisplayState?> = _state.asStateFlow()

    private val _insetsRequest = MutableStateFlow<InsetsRequest?>(null)
    val insetsRequest: StateFlow<InsetsRequest?> = _insetsRequest.asStateFlow()

    private val _providedInsets = MutableStateFlow<ProvidedInsets?>(null)
    val providedInsets: StateFlow<ProvidedInsets?> = _providedInsets.asStateFlow()

    @Volatile private var touchableRegions: List<ScreenRect> = emptyList()

    fun getProvidedInsets(geometry: CarGeometry): ScreenInsets? {
        val current = insetsRequest.value
        if (current?.geometry != geometry) {
            _insetsRequest.value = InsetsRequest((current?.id ?: 0) + 1, geometry)
            return null
        }
        return providedInsets.value?.takeIf { it.requestId == current.id }?.insets
    }

    fun setProvidedInsets(requestId: Int, insets: ScreenInsets) {
        _providedInsets.value = ProvidedInsets(requestId, insets)
    }

    fun setTouchableRegions(regions: List<ScreenRect>) {
        touchableRegions = regions
    }

    fun takesTouchAt(x: Int, y: Int): Boolean = touchableRegions.any { it.contains(x, y) }

    fun clearPicture() {
        state.value?.clearPicture?.invoke()
    }

    fun onCreated(surface: Surface, layout: CarLayout, clearPicture: () -> Unit) {
        _state.value = SystemUiDisplayState(surface, layout, clearPicture)
    }

    fun onLayout(layout: CarLayout) {
        _state.update { it?.copy(layout = layout) }
    }

    fun onReleased() {
        touchableRegions = emptyList()
        _state.value = null
    }
}
