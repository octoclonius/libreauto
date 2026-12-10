package io.github.octoclonius.libreauto.car

import android.content.Context
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.car.api.height
import io.github.octoclonius.libreauto.car.api.width
import io.github.octoclonius.libreauto.car.calls.CallScreenHost
import io.github.octoclonius.libreauto.car.calls.CallScreenState
import io.github.octoclonius.libreauto.car.designsystem.component.RetainedVisibility
import io.github.octoclonius.libreauto.car.overlay.PopUpHost
import io.github.octoclonius.libreauto.car.quicksettings.QuickSettingsHost
import io.github.octoclonius.libreauto.car.quicksettings.QuickSettingsState
import io.github.octoclonius.libreauto.car.rail.RailHost
import io.github.octoclonius.libreauto.car.rail.RailState
import io.github.octoclonius.libreauto.projection.CarSession
import io.github.octoclonius.libreauto.projection.display.SystemUiDisplayState
import java.io.Closeable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

internal class SystemUiHost(
    context: Context,
    private val session: CarSession,
    private val rail: RailHost,
    private val railState: RailState,
    private val quickSettings: QuickSettingsHost,
    private val quickSettingsState: QuickSettingsState,
    private val popUp: PopUpHost,
    private val callScreen: CallScreenHost,
    private val callScreenState: CallScreenState,
) : Closeable {

    private val systemUi = session.displays.systemUi
    private val presentation =
        CarPresentation(context) {
            val display by systemUi.state.collectAsStateWithLifecycle()
            display?.let { Content(remember(it) { layoutOf(it) }) }
        }

    fun start(scope: CoroutineScope) {
        scope.launch { systemUi.state.distinctUntilChangedBy { it?.surface }.collect(::show) }
        scope.launch { systemUi.input.touches.collect(presentation::dispatchTouchEvent) }
        scope.launch {
            combine(
                    systemUi.state.filterNotNull(),
                    railState.closingTaskId,
                    quickSettingsState.isOpen,
                    callScreenState.isShown,
                    popUp.touchArea,
                ) { display, closingTaskId, isQuickSettingsOpen, isCallScreenShown, popUpArea ->
                    touchableRegions(
                        layoutOf(display),
                        closingTaskId != null,
                        isQuickSettingsOpen,
                        isCallScreenShown,
                        popUpArea,
                    )
                }
                .collect(systemUi::setTouchableRegions)
        }
    }

    override fun close() {
        presentation.close()
    }

    private fun show(display: SystemUiDisplayState?) {
        if (display == null) {
            presentation.close()
        } else {
            presentation.show(display.surface, display.width, display.height, display.densityDpi)
        }
    }

    @Composable
    private fun Content(layout: SystemUiLayout) {
        val isQuickSettingsOpen by quickSettingsState.isOpen.collectAsStateWithLifecycle()
        val closingTaskId by railState.closingTaskId.collectAsStateWithLifecycle()
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.at(layout.apps)) { callScreen.Content() }
            if (isQuickSettingsOpen) {
                Box(Modifier.at(layout.apps).onEachDown { quickSettingsState.close() })
            }
            RetainedVisibility(isQuickSettingsOpen, Modifier.at(layout.apps)) {
                quickSettings.Content(layout)
            }
            Box(Modifier.at(layout.apps)) { popUp.Content() }
            Box(Modifier.at(layout.rail)) { rail.Content(layout) }
            if (isQuickSettingsOpen) {
                Box(Modifier.at(layout.rail).onEachDown { quickSettingsState.close() })
            }
            if (closingTaskId != null) {
                Box(Modifier.at(layout.apps).onEachDown { railState.cancelClosing() })
            }
        }
    }
}

private fun layoutOf(display: SystemUiDisplayState): SystemUiLayout =
    systemUiLayout(display.geometry).copy(apps = display.apps)

private fun Modifier.at(area: ScreenRect): Modifier = offset {
    IntOffset(area.left, area.top)
}
    .layout { measurable, _ ->
        val placeable = measurable.measure(Constraints.fixed(area.width, area.height))
        layout(area.width, area.height) { placeable.place(0, 0) }
    }

private fun Modifier.onEachDown(onDown: () -> Unit): Modifier =
    pointerInput(onDown) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false).consume()
            onDown()
            do {
                val event = awaitPointerEvent()
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }
