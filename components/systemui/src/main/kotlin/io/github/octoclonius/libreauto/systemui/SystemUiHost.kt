package io.github.octoclonius.libreauto.systemui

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
import io.github.octoclonius.libreauto.car.component.CarSystemUiSession
import io.github.octoclonius.libreauto.car.designsystem.component.RetainedVisibility
import io.github.octoclonius.libreauto.systemui.calls.CallScreenHost
import io.github.octoclonius.libreauto.systemui.calls.CallScreenState
import io.github.octoclonius.libreauto.systemui.overlay.PopUpHost
import io.github.octoclonius.libreauto.systemui.quicksettings.QuickSettingsHost
import io.github.octoclonius.libreauto.systemui.quicksettings.QuickSettingsState
import io.github.octoclonius.libreauto.systemui.rail.RailHost
import io.github.octoclonius.libreauto.systemui.rail.RailState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

internal class SystemUiHost(
    private val session: CarSystemUiSession,
    private val isOnScreen: StateFlow<Boolean>,
    private val screen: StateFlow<SystemUiScreen?>,
    private val rail: RailHost,
    private val railState: RailState,
    private val quickSettings: QuickSettingsHost,
    private val quickSettingsState: QuickSettingsState,
    private val popUp: PopUpHost,
    private val callScreen: CallScreenHost,
    private val callScreenState: CallScreenState,
) {

    fun start(scope: CoroutineScope) {
        scope.launch {
            val regions =
                combine(
                    screen.filterNotNull(),
                    railState.closingTaskId,
                    quickSettingsState.isOpen,
                    callScreenState.isShown,
                    popUp.touchArea,
                ) { shown, closingTaskId, isQuickSettingsOpen, isCallScreenShown, popUpArea ->
                    touchableRegions(
                        layoutOf(shown),
                        closingTaskId != null,
                        isQuickSettingsOpen,
                        isCallScreenShown,
                        popUpArea,
                    )
                }
            combine(isOnScreen, regions) { isShown, shownRegions ->
                    if (isShown) shownRegions else emptyList()
                }
                .collect(session::setTouchableRegions)
        }
    }

    @Composable
    fun Content() {
        val shown by screen.collectAsStateWithLifecycle()
        shown?.let { Content(remember(it) { layoutOf(it) }) }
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

private fun layoutOf(screen: SystemUiScreen): SystemUiLayout =
    systemUiLayout(screen.geometry).copy(apps = screen.apps)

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
