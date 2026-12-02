package io.github.octoclonius.libreauto.car.overlay

import android.content.Context
import androidx.compose.runtime.Composable
import io.github.octoclonius.libreauto.car.CarDisplayWindow
import io.github.octoclonius.libreauto.car.showCarDisplayWindow
import io.github.octoclonius.libreauto.projection.display.OverlayDisplay
import io.github.octoclonius.libreauto.projection.display.OverlayDisplayState
import java.io.Closeable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class OverlayHost(
    context: Context,
    private val overlay: OverlayDisplay,
    private val content: @Composable () -> Unit,
) : Closeable {

    private val context = context.applicationContext
    private var window: CarDisplayWindow? = null

    fun start(scope: CoroutineScope) {
        scope.launch { overlay.state.collect(::show) }
        scope.launch { overlay.input.touches.collect { window?.dispatchTouchEvent(it) } }
    }

    override fun close() {
        window?.dismiss()
        window = null
    }

    private fun show(state: OverlayDisplayState?) {
        window?.dismiss()
        window = null
        if (state == null) return
        window =
            showCarDisplayWindow(context, state.id, overlay.name, isTranslucent = true, content)
    }
}
