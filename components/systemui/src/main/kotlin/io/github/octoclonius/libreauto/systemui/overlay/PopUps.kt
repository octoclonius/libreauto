package io.github.octoclonius.libreauto.systemui.overlay

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Rect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.systemui.calls.IncomingCallPopUp
import io.github.octoclonius.libreauto.systemui.calls.IncomingCallState
import io.github.octoclonius.libreauto.systemui.notifications.HeadsUp
import io.github.octoclonius.libreauto.systemui.notifications.HeadsUpState
import kotlin.math.ceil
import kotlin.math.floor

@Composable
internal fun PopUps(
    headsUpState: HeadsUpState,
    incomingCallState: IncomingCallState,
    onIncomingCallClick: (Int) -> Unit,
) {
    val headsUp by headsUpState.headsUp.collectAsStateWithLifecycle()
    val incoming by incomingCallState.incoming.collectAsStateWithLifecycle()
    HeadsUp(
        headsUp = headsUp,
        onClick = headsUpState::open,
        onHide = headsUpState::hide,
        onDismiss = headsUpState::dismiss,
        onHold = headsUpState::hold,
        onBounds = headsUpState::onBounds,
    )
    IncomingCallPopUp(
        incoming = incoming,
        onAnswer = incomingCallState::answer,
        onReject = incomingCallState::reject,
        onOpen = onIncomingCallClick,
        onHide = incomingCallState::hide,
        onBounds = incomingCallState::onBounds,
    )
}

internal fun touchArea(headsUp: Rect?, call: Rect?): ScreenRect? {
    val shown = listOfNotNull(headsUp, call)
    if (shown.isEmpty()) return null
    return ScreenRect(
        floor(shown.minOf { it.left }).toInt(),
        floor(shown.minOf { it.top }).toInt(),
        ceil(shown.maxOf { it.right }).toInt(),
        ceil(shown.maxOf { it.bottom }).toInt(),
    )
}
