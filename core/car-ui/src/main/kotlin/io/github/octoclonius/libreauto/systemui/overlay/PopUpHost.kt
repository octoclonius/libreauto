package io.github.octoclonius.libreauto.systemui.overlay

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Rect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.systemui.calls.IncomingCallPopUp
import io.github.octoclonius.libreauto.systemui.calls.IncomingCallState
import io.github.octoclonius.libreauto.systemui.notifications.HeadsUp
import io.github.octoclonius.libreauto.systemui.notifications.NotificationsState
import kotlin.math.ceil
import kotlin.math.floor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine

internal class PopUpHost(
    private val notifications: NotificationsState,
    private val incomingCall: IncomingCallState,
    private val onIncomingCallClick: (Int) -> Unit,
) {

    private val headsUpBounds = MutableStateFlow<Rect?>(null)
    private val callBounds = MutableStateFlow<Rect?>(null)

    val touchArea: Flow<ScreenRect?> = combine(headsUpBounds, callBounds, ::touchArea)

    @Composable
    fun Content() {
        PopUpContent(
            notifications,
            incomingCall,
            onIncomingCallClick,
            onHeadsUpBounds = { headsUpBounds.value = it },
            onCallBounds = { callBounds.value = it },
        )
    }
}

@Composable
private fun PopUpContent(
    notifications: NotificationsState,
    incomingCall: IncomingCallState,
    onIncomingCallClick: (Int) -> Unit,
    onHeadsUpBounds: (Rect?) -> Unit,
    onCallBounds: (Rect?) -> Unit,
) {
    val headsUp by notifications.headsUp.collectAsStateWithLifecycle()
    val incoming by incomingCall.incoming.collectAsStateWithLifecycle()
    HeadsUp(
        headsUp = headsUp,
        onClick = notifications::openHeadsUp,
        onHide = notifications::hideHeadsUp,
        onDismiss = notifications::dismissHeadsUp,
        onHold = notifications::holdHeadsUp,
        onBounds = onHeadsUpBounds,
    )
    IncomingCallPopUp(
        incoming = incoming,
        onAnswer = incomingCall::answer,
        onReject = incomingCall::reject,
        onOpen = onIncomingCallClick,
        onHide = incomingCall::hide,
        onBounds = onCallBounds,
    )
}

private fun touchArea(headsUp: Rect?, call: Rect?): ScreenRect? {
    val shown = listOfNotNull(headsUp, call)
    if (shown.isEmpty()) return null
    return ScreenRect(
        floor(shown.minOf { it.left }).toInt(),
        floor(shown.minOf { it.top }).toInt(),
        ceil(shown.maxOf { it.right }).toInt(),
        ceil(shown.maxOf { it.bottom }).toInt(),
    )
}
