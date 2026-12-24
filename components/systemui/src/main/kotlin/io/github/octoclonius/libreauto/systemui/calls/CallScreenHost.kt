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
        val shown by state.shown.collectAsStateWithLifecycle()
        RetainedCallScreen(
            shown == CallScreenEntry.InCall,
            state.inCallScreen,
            state::perform,
        )
        RetainedCallScreen(
            shown is CallScreenEntry.Ringing,
            state.ringingScreen,
            state::perform,
        )
    }
}

@Composable
private fun RetainedCallScreen(
    isShown: Boolean,
    screen: StateFlow<CallScreenUiState?>,
    onAction: (CallAction) -> Unit,
) {
    val uiState by screen.collectAsStateWithLifecycle()
    val current = uiState ?: return
    RetainedVisibility(isShown, Modifier.fillMaxSize()) { CallScreen(current, onAction) }
}
