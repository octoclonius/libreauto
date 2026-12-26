package io.github.octoclonius.libreauto.systemui.notifications

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import io.github.octoclonius.libreauto.systemui.overlay.PopUp
import io.github.octoclonius.libreauto.systemui.overlay.PopUpDefaults

@Composable
internal fun HeadsUp(
    headsUp: NotificationUiState?,
    onClick: (NotificationUiState) -> Unit,
    onHide: () -> Unit,
    onDismiss: (NotificationUiState) -> Unit,
    onHold: (Boolean) -> Unit,
    onBounds: (Rect?) -> Unit,
) {
    PopUp(
        headsUp,
        key = { it.notification.key },
        onHide = onHide,
        onBounds = onBounds,
        modifier = Modifier.holdOnTouch(onHold),
    ) { shown ->
        DismissibleNotificationCard(
            shown,
            PopUpDefaults.color,
            onClick = onClick,
            onDismiss = onDismiss,
            border = PopUpDefaults.border,
        )
    }
}

private fun Modifier.holdOnTouch(onHold: (Boolean) -> Unit): Modifier =
    pointerInput(onHold) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            onHold(true)
            try {
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                } while (event.changes.any { it.pressed })
            } finally {
                onHold(false)
            }
        }
    }
