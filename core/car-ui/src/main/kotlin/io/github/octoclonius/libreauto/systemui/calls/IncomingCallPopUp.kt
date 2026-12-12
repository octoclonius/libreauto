package io.github.octoclonius.libreauto.systemui.calls

import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Rect
import io.github.octoclonius.libreauto.systemui.overlay.PopUp
import io.github.octoclonius.libreauto.systemui.overlay.PopUpDefaults

@Composable
internal fun IncomingCallPopUp(
    incoming: CallUiState?,
    onAnswer: (Int) -> Unit,
    onReject: (Int) -> Unit,
    onOpen: (Int) -> Unit,
    onHide: () -> Unit,
    onBounds: (Rect?) -> Unit,
) {
    PopUp(
        incoming,
        key = { it.call.id },
        onHide = onHide,
        onBounds = onBounds,
    ) { shown ->
        CallCard(
            shown,
            PopUpDefaults.color,
            border = PopUpDefaults.border,
            onClick = { onOpen(shown.call.id) },
        ) {
            RingingCallButtons(
                onReject = { onReject(shown.call.id) },
                onAnswer = { onAnswer(shown.call.id) },
            )
        }
    }
}
