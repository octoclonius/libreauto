package io.github.octoclonius.libreauto.systemui

import android.content.Context
import io.github.octoclonius.libreauto.car.api.CarStatusBar
import io.github.octoclonius.libreauto.car.component.CarSystemUiSession
import io.github.octoclonius.libreauto.systemui.calls.CallCardState
import io.github.octoclonius.libreauto.systemui.calls.CallScreenState
import io.github.octoclonius.libreauto.systemui.calls.CallUiState
import io.github.octoclonius.libreauto.systemui.calls.CallUiStateLoader
import io.github.octoclonius.libreauto.systemui.calls.IncomingCallState
import io.github.octoclonius.libreauto.systemui.notifications.HeadsUpState
import io.github.octoclonius.libreauto.systemui.notifications.NotificationsState
import io.github.octoclonius.libreauto.systemui.overlay.touchArea
import io.github.octoclonius.libreauto.systemui.quicksettings.QuickSettingsState
import io.github.octoclonius.libreauto.systemui.rail.RailState
import java.io.Closeable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal class CarUi(
    context: Context,
    container: SystemUiContainer,
    session: CarSystemUiSession,
    isOnScreen: StateFlow<Boolean>,
    screen: StateFlow<SystemUiScreen?>,
    tasks: StateFlow<CarTasksState>,
    isClusterProjected: StateFlow<Boolean>,
) : Closeable {

    private val scope = MainScope()
    private val calls = container.callRepository
    private val carDensities = screen.mapNotNull { it?.geometry?.densityDpi }.distinctUntilChanged()
    private val callUiStates: StateFlow<List<CallUiState>> =
        combine(calls.calls, carDensities, CallUiStateLoader(context)::uiStates)
            .flowOn(Dispatchers.IO)
            .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val statusBar: CarStatusBar = session.statusBar
    val layout: StateFlow<SystemUiLayout?> =
        screen
            .map { shown -> shown?.let { systemUiLayout(it.geometry, it.apps) } }
            .stateIn(scope, SharingStarted.Eagerly, null)
    val incomingCall = IncomingCallState(scope, calls, callUiStates)
    val callScreen = CallScreenState(scope, calls, callUiStates, incomingCall.incoming)
    val callCard = CallCardState(scope, calls, callUiStates, incomingCall.incoming)
    val rail =
        RailState(
            context,
            scope,
            tasks,
            carDensities,
            container.railOrderRepository,
            calls.calls,
            callScreen.shown,
        )
    val quickSettings =
        QuickSettingsState(scope, session, container.phoneSettingsRepository, isOnScreen)
    val navigation =
        CarNavigation(
            context,
            session,
            tasks,
            isClusterProjected,
            rail,
            quickSettings,
            calls.calls,
            callScreen,
            incomingCall,
        )
    val notifications =
        NotificationsState(
            context,
            scope,
            session,
            container.notificationRepository,
            carDensities,
            navigation::onPendingIntent,
        )
    val headsUp =
        HeadsUpState(
            context,
            scope,
            container.notificationRepository,
            notifications,
            incomingCall.incoming,
            quickSettings.isOpen,
        )

    init {
        scope.launch {
            val regions =
                combine(
                    layout.filterNotNull(),
                    rail.closingTaskId,
                    quickSettings.isOpen,
                    callScreen.shown,
                    combine(headsUp.bounds, incomingCall.bounds, ::touchArea),
                ) { layout, closingTaskId, isQuickSettingsOpen, shownCallScreen, popUpArea ->
                    touchableRegions(
                        layout,
                        closingTaskId != null,
                        isQuickSettingsOpen,
                        shownCallScreen != null,
                        popUpArea,
                    )
                }
            combine(isOnScreen, regions) { isShown, shownRegions ->
                    if (isShown) shownRegions else emptyList()
                }
                .collect(session::setTouchableRegions)
        }
    }

    override fun close() {
        scope.cancel()
    }
}
