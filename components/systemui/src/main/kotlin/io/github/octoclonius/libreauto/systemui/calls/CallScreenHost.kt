package io.github.octoclonius.libreauto.systemui.calls

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.octoclonius.libreauto.car.designsystem.component.RetainedVisibility
import kotlinx.coroutines.flow.StateFlow

internal class CallScreenHost(private val state: CallScreenState) {

    @Composable
    fun Content() {
        val surfaces by state.surfaces.collectAsStateWithLifecycle()
        CallScreenSurfaceContent(
            surfaces.shown == CallScreenSurface.Ongoing,
            state.ongoingScreen,
            state::perform,
        )
        CallScreenSurfaceContent(
            surfaces.shown == CallScreenSurface.Ringing,
            state.ringingScreen,
            state::perform,
        )
    }
}

@Composable
private fun CallScreenSurfaceContent(
    isShown: Boolean,
    screen: StateFlow<CallScreenUiState?>,
    onAction: (CallAction) -> Unit,
) {
    val uiState by screen.collectAsStateWithLifecycle()
    val shown = uiState ?: return
    RetainedVisibility(isShown, Modifier.fillMaxSize()) { CallScreen(shown, onAction) }
}
