package io.github.octoclonius.libreauto.systemui.calls

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.octoclonius.libreauto.car.designsystem.theme.CALL_NOTIFICATION_ANSWER_COLOR
import io.github.octoclonius.libreauto.car.designsystem.theme.CALL_NOTIFICATION_DECLINE_COLOR
import io.github.octoclonius.libreauto.systemui.R

private val MEDIUM_ICON_BUTTON_CONTAINER_HEIGHT = 56.dp
internal val MEDIUM_ICON_BUTTON_ICON_SIZE = 24.dp

@Composable
internal fun AnswerButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    CallActionButton(
        R.string.answer,
        R.drawable.ic_call,
        CALL_NOTIFICATION_ANSWER_COLOR,
        onClick,
        modifier,
    )
}

@Composable
internal fun RejectButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    CallActionButton(
        R.string.decline,
        R.drawable.ic_call_end,
        CALL_NOTIFICATION_DECLINE_COLOR,
        onClick,
        modifier,
    )
}

@Composable
internal fun DisconnectButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    CallActionButton(
        R.string.hang_up,
        R.drawable.ic_call_end,
        CALL_NOTIFICATION_DECLINE_COLOR,
        onClick,
        modifier,
    )
}

@Composable
private fun CallActionButton(
    @StringRes label: Int,
    @DrawableRes icon: Int,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    FilledIconButton(
        onClick,
        modifier.size(MEDIUM_ICON_BUTTON_CONTAINER_HEIGHT),
        shape = CircleShape,
        colors =
            IconButtonDefaults.filledIconButtonColors(
                containerColor = color,
                contentColor = Color.White,
            ),
    ) {
        Icon(
            painterResource(icon),
            stringResource(label),
            Modifier.size(MEDIUM_ICON_BUTTON_ICON_SIZE),
        )
    }
}
