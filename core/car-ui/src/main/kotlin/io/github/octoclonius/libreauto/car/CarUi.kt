package io.github.octoclonius.libreauto.car

import android.content.Context
import android.view.MotionEvent
import io.github.octoclonius.libreauto.car.api.CarStatusBar
import io.github.octoclonius.libreauto.car.api.ICarSystemUiSession
import io.github.octoclonius.libreauto.car.calls.CallCardState
import io.github.octoclonius.libreauto.car.calls.CallScreenHost
import io.github.octoclonius.libreauto.car.calls.CallScreenState
import io.github.octoclonius.libreauto.car.calls.CallUiStates
import io.github.octoclonius.libreauto.car.calls.IncomingCallState
import io.github.octoclonius.libreauto.car.notifications.NotificationsState
import io.github.octoclonius.libreauto.car.overlay.PopUpHost
import io.github.octoclonius.libreauto.car.quicksettings.QuickSettingsHost
import io.github.octoclonius.libreauto.car.quicksettings.QuickSettingsState
import io.github.octoclonius.libreauto.car.rail.RailHost
import io.github.octoclonius.libreauto.car.rail.RailOrderRepository
import io.github.octoclonius.libreauto.car.rail.RailState
import io.github.octoclonius.libreauto.projection.calls.CallRepository
import io.github.octoclonius.libreauto.projection.notifications.NotificationRepository
import io.github.octoclonius.libreauto.projection.settings.PhoneSettingsRepository
import java.io.Closeable
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapNotNull

internal class CarUi(
    context: Context,
    session: ICarSystemUiSession,
    statusBar: CarStatusBar,
    surface: StateFlow<SystemUiSurface?>,
    screen: StateFlow<SystemUiScreen?>,
    tasks: StateFlow<CarTasksState>,
    phoneSettings: PhoneSettingsRepository,
    railOrder: RailOrderRepository,
    notificationRepository: NotificationRepository,
    callRepository: CallRepository,
) : Closeable {

    private val carDensities = screen.mapNotNull { it?.geometry?.densityDpi }.distinctUntilChanged()
    private val rail = RailState()
    private val quickSettings = QuickSettingsState()
    private val callUiStates = CallUiStates(context, carDensities)
    private val incomingCall = IncomingCallState(callRepository, callUiStates)
    private val callScreen = CallScreenState(callRepository, callUiStates, incomingCall.call)
    val navigation =
        CarNavigation(session, tasks, surface, rail, quickSettings, callScreen, incomingCall)

    private val scope = MainScope()
    private val railHost =
        RailHost(
            tasks,
            statusBar,
            carDensities,
            rail,
            railOrder,
            navigation,
            callRepository.calls,
            callScreen.isShown,
        )
    private val callCard = CallCardState(callRepository, incomingCall.call, callUiStates)
    private val notifications =
        NotificationsState(
            context,
            notificationRepository,
            quickSettings,
            carDensities,
            session::showActivity,
            incomingCall.isShown,
        )
    private val quickSettingsHost =
        QuickSettingsHost(
            session,
            surface,
            quickSettings,
            phoneSettings,
            notifications,
            callCard,
            navigation::onCallCardClick,
        )
    private val popUpHost = PopUpHost(notifications, incomingCall, navigation::onIncomingCallClick)
    private val systemUiHost =
        SystemUiHost(
            context,
            session,
            surface,
            screen,
            railHost,
            rail,
            quickSettingsHost,
            quickSettings,
            popUpHost,
            CallScreenHost(callScreen),
            callScreen,
        )

    fun start() {
        railHost.start(scope)
        notifications.start(scope)
        quickSettingsHost.start(scope)
        incomingCall.start(scope)
        callCard.start(scope)
        callScreen.start(scope)
        systemUiHost.start(scope)
    }

    fun dispatchTouchEvent(event: MotionEvent) {
        systemUiHost.dispatchTouchEvent(event)
    }

    override fun close() {
        scope.cancel()
        systemUiHost.close()
    }
}
