package io.github.octoclonius.libreauto.car.overlay

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toAndroidRectF
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.octoclonius.libreauto.car.calls.IncomingCallPopUp
import io.github.octoclonius.libreauto.car.calls.IncomingCallState
import io.github.octoclonius.libreauto.car.notifications.HeadsUp
import io.github.octoclonius.libreauto.car.notifications.NotificationsState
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

    val touchArea: Flow<android.graphics.Rect?> = combine(headsUpBounds, callBounds, ::touchArea)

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

private fun touchArea(headsUp: Rect?, call: Rect?): android.graphics.Rect? {
    val shown = listOfNotNull(headsUp, call)
    if (shown.isEmpty()) return null
    val area = android.graphics.Rect()
    for (bounds in shown) {
        val rounded = android.graphics.Rect()
        bounds.toAndroidRectF().roundOut(rounded)
        area.union(rounded)
    }
    return area
}
