package io.github.octoclonius.libreauto.systemui.calls

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.octoclonius.libreauto.car.designsystem.component.RetainedVisibility

@Composable
internal fun CallScreens(state: CallScreenState) {
    val shown by state.shown.collectAsStateWithLifecycle()
    val inCall by state.inCallScreen.collectAsStateWithLifecycle()
    val ringing by state.ringingScreen.collectAsStateWithLifecycle()
    inCall?.let { screen ->
        RetainedVisibility(shown == CallScreenEntry.InCall, Modifier.fillMaxSize()) {
            InCallScreen(screen, state::perform)
        }
    }
    ringing?.let { screen ->
        RetainedVisibility(shown is CallScreenEntry.Ringing, Modifier.fillMaxSize()) {
            RingingScreen(screen, state::perform)
        }
    }
}
