package io.github.octoclonius.libreauto.systemui

import android.content.Context
import androidx.compose.runtime.Composable
import io.github.octoclonius.libreauto.car.api.CarStatusBar
import io.github.octoclonius.libreauto.car.component.CarSystemUiSession
import io.github.octoclonius.libreauto.systemui.calls.CallCardState
import io.github.octoclonius.libreauto.systemui.calls.CallRepository
import io.github.octoclonius.libreauto.systemui.calls.CallScreenState
import io.github.octoclonius.libreauto.systemui.calls.CallUiStateLoader
import io.github.octoclonius.libreauto.systemui.calls.IncomingCallState
import io.github.octoclonius.libreauto.systemui.notifications.NotificationRepository
import io.github.octoclonius.libreauto.systemui.notifications.NotificationsState
import io.github.octoclonius.libreauto.systemui.overlay.PopUpHost
import io.github.octoclonius.libreauto.systemui.quicksettings.PhoneSettingsRepository
import io.github.octoclonius.libreauto.systemui.quicksettings.QuickSettingsHost
import io.github.octoclonius.libreauto.systemui.quicksettings.QuickSettingsState
import io.github.octoclonius.libreauto.systemui.rail.RailHost
import io.github.octoclonius.libreauto.systemui.rail.RailOrderRepository
import io.github.octoclonius.libreauto.systemui.rail.RailState
import java.io.Closeable
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapNotNull

internal class CarUi(
    context: Context,
    session: CarSystemUiSession,
    statusBar: CarStatusBar,
    isOnScreen: StateFlow<Boolean>,
    screen: StateFlow<SystemUiScreen?>,
    tasks: StateFlow<CarTasksState>,
    isClusterProjected: StateFlow<Boolean>,
    phoneSettings: PhoneSettingsRepository,
    railOrder: RailOrderRepository,
    notificationRepository: NotificationRepository,
    callRepository: CallRepository,
) : Closeable {

    private val scope = MainScope()
    private val carDensities = screen.mapNotNull { it?.geometry?.densityDpi }.distinctUntilChanged()
    private val rail = RailState()
    private val quickSettings = QuickSettingsState()
    private val callUiStateLoader = CallUiStateLoader(context, carDensities)
    private val incomingCall = IncomingCallState(scope, callRepository, callUiStateLoader)
    private val callScreen =
        CallScreenState(scope, callRepository, callUiStateLoader, incomingCall.popUpCall)
    val navigation =
        CarNavigation(
            context,
            session,
            tasks,
            isClusterProjected,
            rail,
            quickSettings,
            callRepository.calls,
            callScreen,
            incomingCall,
        )

    private val railHost =
        RailHost(
            scope,
            tasks,
            statusBar,
            carDensities,
            rail,
            railOrder,
            navigation,
            callRepository.calls,
            callScreen.shown,
        )
    private val callCard =
        CallCardState(scope, callRepository, incomingCall.popUpCall, callUiStateLoader)
    private val notifications =
        NotificationsState(
            scope,
            context,
            notificationRepository,
            carDensities,
            session,
            incomingCall.popUpCall,
            quickSettings.isOpen,
            navigation::onPendingIntent,
        )
    private val quickSettingsHost =
        QuickSettingsHost(
            scope,
            session,
            isOnScreen,
            quickSettings,
            phoneSettings,
            notifications,
            callCard,
            navigation::onCallCardClick,
            navigation::onPendingIntent,
        )
    private val popUpHost = PopUpHost(notifications, incomingCall, navigation::onIncomingCallClick)
    private val systemUiHost =
        SystemUiHost(
            scope,
            session,
            isOnScreen,
            screen,
            railHost,
            rail,
            quickSettingsHost,
            quickSettings,
            popUpHost,
            callScreen,
        )

    @Composable
    fun Content() {
        systemUiHost.Content()
    }

    override fun close() {
        scope.cancel()
    }
}
