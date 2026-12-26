package io.github.octoclonius.libreauto.systemui.notifications

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@Composable
internal fun DismissibleNotificationCard(
    item: NotificationUiState,
    color: Color,
    onClick: (NotificationUiState) -> Unit,
    onDismiss: (NotificationUiState) -> Unit,
    modifier: Modifier = Modifier,
    border: BorderStroke? = null,
) {
    val positionalThreshold = SwipeToDismissBoxDefaults.positionalThreshold
    val state = remember {
        SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled, positionalThreshold)
    }
    SwipeToDismissBox(
        state,
        backgroundContent = {},
        modifier = modifier,
        onDismiss = { onDismiss(item) },
    ) {
        NotificationCard(item, color, onClick = { onClick(item) }, border = border)
    }
}
