package io.github.octoclonius.libreauto.car.overlay

import android.content.Context
import androidx.compose.runtime.Composable
import io.github.octoclonius.libreauto.car.CarPresentation
import io.github.octoclonius.libreauto.projection.display.OverlayDisplay
import io.github.octoclonius.libreauto.projection.display.OverlayDisplayState
import java.io.Closeable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class OverlayHost(
    context: Context,
    private val overlay: OverlayDisplay,
    content: @Composable () -> Unit,
) : Closeable {

    private val presentation = CarPresentation(context, overlay.name, isTranslucent = true, content)

    fun start(scope: CoroutineScope) {
        scope.launch { overlay.state.collect(::show) }
        scope.launch { overlay.input.touches.collect(presentation::dispatchTouchEvent) }
    }

    override fun close() {
        presentation.close()
    }

    private fun show(state: OverlayDisplayState?) {
        if (state == null) {
            presentation.close()
        } else {
            presentation.show(state.surface, state.width, state.height, state.densityDpi)
        }
    }
}
