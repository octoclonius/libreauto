package io.github.octoclonius.libreauto.systemui

import android.content.Context
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import io.github.octoclonius.libreauto.car.component.CarSystemUiSession
import io.github.octoclonius.libreauto.systemui.calls.CallCardState
import io.github.octoclonius.libreauto.systemui.calls.CallScreenState
import io.github.octoclonius.libreauto.systemui.calls.CallUiState
import io.github.octoclonius.libreauto.systemui.calls.CallUiStateLoader
import io.github.octoclonius.libreauto.systemui.calls.IncomingCallState
import io.github.octoclonius.libreauto.systemui.notifications.HeadsUpState
import io.github.octoclonius.libreauto.systemui.notifications.NotificationsState
import io.github.octoclonius.libreauto.systemui.quicksettings.QuickSettingsState
import io.github.octoclonius.libreauto.systemui.rail.RailState
import kotlinx.coroutines.Dispatchers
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
    screen: StateFlow<SystemUiScreen?>,
    tasks: StateFlow<CarTasksState>,
    isAllAppsOpen: StateFlow<Boolean>,
    isClusterProjected: StateFlow<Boolean>,
) {

    private val scope = session.lifecycleScope
    private val calls = container.callRepository
    private val carDensities = screen.mapNotNull { it?.geometry?.densityDpi }.distinctUntilChanged()
    private val callUiStates: StateFlow<List<CallUiState>> =
        combine(calls.calls, carDensities, CallUiStateLoader(context)::uiStates)
            .flowOn(Dispatchers.IO)
            .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val layout: StateFlow<SystemUiLayout?> =
        screen
            .map { shown ->
                shown?.let { systemUiLayout(it.geometry, it.apps, session.car.isDriverOnRight) }
            }
            .stateIn(scope, SharingStarted.Eagerly, null)
    val incomingCall = IncomingCallState(scope, calls, callUiStates)
    val callScreen = CallScreenState(scope, calls, callUiStates, incomingCall.incoming)
    val callCard = CallCardState(scope, calls, callUiStates, incomingCall.incoming)
    val rail =
        RailState(
            context,
            scope,
            tasks,
            isAllAppsOpen,
            carDensities,
            container.railOrderRepository,
            calls.calls,
            callScreen.shown,
        )
    val quickSettings = QuickSettingsState(session, container.phoneSettingsRepository)
    val navigation =
        CarNavigation(
            context,
            session,
            tasks,
            isAllAppsOpen,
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
            navigation::onCloseSystemDialogs,
        )
    val headsUp =
        HeadsUpState(
            context,
            scope,
            container.notificationRepository,
            notifications,
            incomingCall.incoming,
            quickSettings.isOpen,
            session.lifecycle.currentStateFlow.map { it.isAtLeast(Lifecycle.State.STARTED) },
        )

    init {
        scope.launch {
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
                .collect(session::setTouchableRegions)
        }
    }
}
