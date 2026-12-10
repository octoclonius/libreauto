package io.github.octoclonius.libreauto.projection.display

import android.graphics.Rect
import android.view.Surface
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class OverlayDisplayState(
    val surface: Surface,
    val width: Int,
    val height: Int,
    val densityDpi: Int,
)

internal interface OverlayLayer {
    fun expect(contentId: Int)

    fun reportDrawn(contentId: Int, latchNanos: Long)
}

class OverlayDisplay internal constructor(val name: String) {
    private val lock = Any()

    private val _state = MutableStateFlow<OverlayDisplayState?>(null)
    val state: StateFlow<OverlayDisplayState?> = _state.asStateFlow()

    val input = DisplayInput()

    @Volatile
    var isShown = false
        internal set

    @Volatile private var touchArea: Rect? = null

    private var layer: OverlayLayer? = null
    private var expectedContent: Int? = null

    fun expect(contentId: Int) {
        synchronized(lock) {
            expectedContent = contentId
            layer?.expect(contentId)
        }
    }

    fun reportDrawn(contentId: Int, latchNanos: Long) {
        synchronized(lock) { layer?.reportDrawn(contentId, latchNanos) }
    }

    fun setTouchArea(area: Rect?) {
        touchArea = area
    }

    internal fun takesTouchAt(x: Int, y: Int): Boolean =
        isShown && touchArea.let { it == null || it.contains(x, y) }

    internal fun onCreated(surface: Surface, layout: CarLayout, layer: OverlayLayer) {
        synchronized(lock) {
            this.layer = layer
            expectedContent?.let(layer::expect)
        }
        _state.value = state(surface, layout)
    }

    internal fun onLayout(surface: Surface, layout: CarLayout) {
        _state.update { if (it?.surface === surface) state(surface, layout) else it }
    }

    internal fun onReleased(surface: Surface) {
        synchronized(lock) { layer = null }
        isShown = false
        _state.update { if (it?.surface === surface) null else it }
    }

    private fun state(surface: Surface, layout: CarLayout) =
        OverlayDisplayState(surface, layout.apps.width, layout.apps.height, layout.format.density)
}
