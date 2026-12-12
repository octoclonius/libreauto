package io.github.octoclonius.libreauto.systemui.quicksettings

import android.app.PendingIntent
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.octoclonius.libreauto.car.api.ICarSystemUiSession
import io.github.octoclonius.libreauto.systemui.SystemUiLayout
import io.github.octoclonius.libreauto.systemui.SystemUiSurface
import io.github.octoclonius.libreauto.systemui.calls.CallCard
import io.github.octoclonius.libreauto.systemui.calls.CallCardState
import io.github.octoclonius.libreauto.systemui.calls.CallStatus
import io.github.octoclonius.libreauto.systemui.calls.CallUiState
import io.github.octoclonius.libreauto.systemui.calls.DisconnectButton
import io.github.octoclonius.libreauto.systemui.calls.PhoneCall
import io.github.octoclonius.libreauto.systemui.calls.RingingCallButtons
import io.github.octoclonius.libreauto.systemui.notifications.NotificationList
import io.github.octoclonius.libreauto.systemui.notifications.NotificationsState
import io.github.octoclonius.libreauto.systemui.settings.PhoneSettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

internal class QuickSettingsHost(
    private val session: ICarSystemUiSession,
    private val surface: StateFlow<SystemUiSurface?>,
    private val state: QuickSettingsState,
    private val phoneSettings: PhoneSettingsRepository,
    private val notifications: NotificationsState,
    private val callCard: CallCardState,
    private val onCallCardClick: (PhoneCall) -> Unit,
) {

    fun start(scope: CoroutineScope) {
        scope.launch { surface.collect { if (it == null) state.close() } }
    }

    @Composable
    fun Content(layout: SystemUiLayout) {
        QuickSettingsContent(
            layout,
            state,
            phoneSettings,
            notifications,
            callCard,
            onCallCardClick,
            session::setPhoneSetting,
            ::showPage,
        )
    }

    private fun showPage(page: PendingIntent) {
        state.close()
        session.showActivity(page)
    }
}

@Composable
private fun QuickSettingsContent(
    layout: SystemUiLayout,
    state: QuickSettingsState,
    phoneSettings: PhoneSettingsRepository,
    notifications: NotificationsState,
    callCard: CallCardState,
    onCallCardClick: (PhoneCall) -> Unit,
    onToggle: (setting: Int, isOn: Boolean) -> Unit,
    onShowPage: (PendingIntent) -> Unit,
) {
    val settings by remember { phoneSettings.settings }.collectAsStateWithLifecycle(null)
    val isOpen by state.isOpen.collectAsStateWithLifecycle()
    val list by notifications.notifications.collectAsStateWithLifecycle()
    val call by callCard.card.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    LaunchedEffect(isOpen) { if (!isOpen) listState.scrollToItem(0) }
    QuickSettingsPanel(
        settings = settings,
        railSide = layout.railSide,
        isDriverOnRight = layout.isDriverOnRight,
        onToggle = onToggle,
        onShowPage = onShowPage,
        hasNotifications = list.isNotEmpty() || call != null,
    ) { contentPadding ->
        NotificationList(
            list,
            onClick = notifications::open,
            onDismiss = notifications::dismiss,
            state = listState,
            contentPadding = contentPadding,
            header = call?.let { shown -> { CallEntry(shown, callCard, onCallCardClick) } },
        )
    }
}

@Composable
private fun CallEntry(uiState: CallUiState, state: CallCardState, onClick: (PhoneCall) -> Unit) {
    val id = uiState.call.id
    val isRinging = uiState.call.status == CallStatus.Ringing
    CallCard(
        uiState,
        MaterialTheme.colorScheme.surfaceContainerHighest,
        onClick = { onClick(uiState.call) },
    ) {
        if (isRinging) {
            RingingCallButtons(onReject = { state.reject(id) }, onAnswer = { state.answer(id) })
        } else {
            DisconnectButton { state.disconnect(id) }
        }
    }
}
