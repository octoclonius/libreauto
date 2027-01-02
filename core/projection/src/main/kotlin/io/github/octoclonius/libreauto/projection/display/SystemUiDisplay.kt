package io.github.octoclonius.libreauto.projection.display

import android.view.Surface
import io.github.octoclonius.libreauto.car.api.CarGeometry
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

internal data class AppsLayoutRequest(val id: Int, val geometry: CarGeometry)

internal data class AppsLayoutAnswer(val requestId: Int, val layout: AppsLayout)

internal class SystemUiDisplay {
    private val _state = MutableStateFlow<SystemUiDisplayState?>(null)
    val state: StateFlow<SystemUiDisplayState?> = _state.asStateFlow()

    private val _appsLayoutRequest = MutableStateFlow<AppsLayoutRequest?>(null)
    val appsLayoutRequest: StateFlow<AppsLayoutRequest?> = _appsLayoutRequest.asStateFlow()

    private val _appsLayoutAnswer = MutableStateFlow<AppsLayoutAnswer?>(null)
    val appsLayoutAnswer: StateFlow<AppsLayoutAnswer?> = _appsLayoutAnswer.asStateFlow()

    @Volatile private var touchableRegions: List<ScreenRect> = emptyList()

    fun getAppsLayout(geometry: CarGeometry): AppsLayout? {
        val current = appsLayoutRequest.value
        if (current?.geometry != geometry) {
            _appsLayoutRequest.value = AppsLayoutRequest((current?.id ?: 0) + 1, geometry)
            return null
        }
        return appsLayoutAnswer.value?.takeIf { it.requestId == current.id }?.layout
    }

    fun setAppsLayout(requestId: Int, layout: AppsLayout) {
        _appsLayoutAnswer.value = AppsLayoutAnswer(requestId, layout)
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
