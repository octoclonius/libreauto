package io.github.octoclonius.libreauto.systemui.calls

import android.text.BidiFormatter
import android.text.TextDirectionHeuristics
import android.text.format.DateUtils
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.octoclonius.libreauto.car.designsystem.component.AppIcon
import io.github.octoclonius.libreauto.car.designsystem.theme.CALL_NOTIFICATION_ANSWER_COLOR
import io.github.octoclonius.libreauto.car.designsystem.theme.CALL_NOTIFICATION_DECLINE_COLOR
import io.github.octoclonius.libreauto.car.designsystem.theme.CarShapes
import io.github.octoclonius.libreauto.car.designsystem.theme.CarSpacing
import io.github.octoclonius.libreauto.systemui.R
import io.github.octoclonius.libreauto.systemui.notifications.IconCircle
import io.github.octoclonius.libreauto.systemui.notifications.NOTIFICATION_ICON_SIZE
import io.github.octoclonius.libreauto.systemui.notifications.cardTextStyle
import io.github.octoclonius.libreauto.systemui.notifications.cardTitleStyle
import io.github.octoclonius.libreauto.telecom.callDurationSeconds
import kotlinx.coroutines.delay

internal val CALLER_AVATAR_SIZE = NOTIFICATION_ICON_SIZE
private val APP_BADGE_SIZE = 20.dp
private val CALL_ICON_SIZE = 24.dp
private val MEDIUM_ICON_BUTTON_CONTAINER_HEIGHT = 56.dp
internal val MEDIUM_ICON_BUTTON_ICON_SIZE = 24.dp
private val CALL_BUTTON_GAP = CarSpacing.extraLarge

@Composable
internal fun CallCard(
    uiState: CallUiState,
    color: Color,
    modifier: Modifier = Modifier,
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    buttons: @Composable () -> Unit,
) {
    val content: @Composable () -> Unit = {
        Row(
            Modifier.padding(horizontal = CarSpacing.large, vertical = CarSpacing.medium),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CallerAvatar(uiState, CALLER_AVATAR_SIZE)
            Spacer(Modifier.width(CarSpacing.medium))
            Column(Modifier.weight(1f)) {
                Text(
                    callerText(uiState.call.caller),
                    style = cardTitleStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                uiState.subtitle?.let { subtitle ->
                    Text(
                        subtitleText(subtitle),
                        style = cardTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(CarSpacing.medium))
            buttons()
        }
    }
    val cardModifier = modifier.fillMaxWidth()
    val contentColor = MaterialTheme.colorScheme.onSurface
    if (onClick == null) {
        Surface(
            modifier = cardModifier,
            shape = CarShapes.largeIncreased,
            color = color,
            contentColor = contentColor,
            border = border,
            content = content,
        )
    } else {
        Surface(
            onClick = onClick,
            modifier = cardModifier,
            shape = CarShapes.largeIncreased,
            color = color,
            contentColor = contentColor,
            border = border,
            content = content,
        )
    }
}

@Composable
internal fun RingingCallButtons(onReject: () -> Unit, onAnswer: () -> Unit) {
    RoundButton(
        stringResource(R.string.decline),
        R.drawable.ic_call_end,
        CALL_NOTIFICATION_DECLINE_COLOR,
        onReject,
    )
    Spacer(Modifier.width(CALL_BUTTON_GAP))
    RoundButton(
        stringResource(R.string.answer),
        R.drawable.ic_call,
        CALL_NOTIFICATION_ANSWER_COLOR,
        onAnswer,
    )
}

@Composable
internal fun DisconnectButton(onDisconnect: () -> Unit) {
    RoundButton(
        stringResource(R.string.hang_up),
        R.drawable.ic_call_end,
        CALL_NOTIFICATION_DECLINE_COLOR,
        onDisconnect,
    )
}

@Composable
internal fun CallerAvatar(uiState: CallUiState, size: Dp) {
    val scale = size / CALLER_AVATAR_SIZE
    val photo = uiState.photo
    val appIcon = uiState.appIcon
    when {
        photo != null ->
            Box(Modifier.size(size)) {
                Image(
                    photo,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
                if (appIcon != null) {
                    AppIcon(appIcon, APP_BADGE_SIZE * scale, Modifier.align(Alignment.BottomEnd))
                }
            }
        appIcon != null -> AppIcon(appIcon, size)
        else ->
            IconCircle(size) {
                Icon(
                    painterResource(R.drawable.ic_call),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(CALL_ICON_SIZE * scale),
                )
            }
    }
}

@Composable
private fun RoundButton(
    label: String,
    @DrawableRes icon: Int,
    color: Color,
    onClick: () -> Unit,
) {
    FilledIconButton(
        onClick,
        Modifier.size(MEDIUM_ICON_BUTTON_CONTAINER_HEIGHT),
        shape = CircleShape,
        colors =
            IconButtonDefaults.filledIconButtonColors(
                containerColor = color,
                contentColor = Color.White,
            ),
    ) {
        Icon(painterResource(icon), label, Modifier.size(MEDIUM_ICON_BUTTON_ICON_SIZE))
    }
}

@Composable
internal fun callerText(caller: Caller): String =
    when (caller) {
        is Caller.Contact -> caller.name
        is Caller.Named -> caller.name
        is Caller.Number -> leftToRight(caller.number.formatted)
        is Caller.Voicemail -> caller.name
        Caller.Private -> stringResource(R.string.caller_private)
        Caller.Payphone -> stringResource(R.string.caller_payphone)
        Caller.Unknown -> stringResource(R.string.caller_unknown)
    }

@Composable
internal fun subtitleText(subtitle: CallSubtitle): String =
    when (subtitle) {
        is CallSubtitle.App -> subtitle.name
        is CallSubtitle.Number -> {
            val number = leftToRight(subtitle.number)
            subtitle.label?.let { stringResource(R.string.caller_number_with_label, it, number) }
                ?: number
        }
        is CallSubtitle.Location -> subtitle.location
        CallSubtitle.Dialing -> stringResource(R.string.call_status_dialing)
        is CallSubtitle.Ongoing -> ongoingText(subtitle.connectTimeMillis)
        CallSubtitle.OnHold -> stringResource(R.string.call_status_on_hold)
        CallSubtitle.HangingUp -> stringResource(R.string.call_status_hanging_up)
        is CallSubtitle.Ended -> subtitle.label ?: stringResource(R.string.call_status_ended)
    }

@Composable
private fun ongoingText(connectTimeMillis: Long): String {
    val nowMillis by
        produceState(System.currentTimeMillis(), connectTimeMillis) {
            while (true) {
                value = System.currentTimeMillis()
                delay(
                    DateUtils.SECOND_IN_MILLIS -
                        (value - connectTimeMillis).mod(DateUtils.SECOND_IN_MILLIS)
                )
            }
        }
    val elapsed = DateUtils.formatElapsedTime(callDurationSeconds(connectTimeMillis, nowMillis))
    return stringResource(R.string.call_status_ongoing, elapsed)
}

private fun leftToRight(number: String): String =
    BidiFormatter.getInstance().unicodeWrap(number, TextDirectionHeuristics.LTR)
