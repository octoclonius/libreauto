package io.github.octoclonius.libreauto.systemui.rail

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.octoclonius.libreauto.car.api.CarStatusBar
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.systemui.CarTasksState
import io.github.octoclonius.libreauto.systemui.SystemUiLayout
import io.github.octoclonius.libreauto.systemui.calls.CallScreenEntry
import io.github.octoclonius.libreauto.systemui.calls.PhoneCall
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

internal class RailHost(
    scope: CoroutineScope,
    private val tasks: StateFlow<CarTasksState>,
    private val statusBar: CarStatusBar,
    private val carDensities: Flow<Int>,
    private val state: RailState,
    private val railOrder: RailOrderRepository,
    private val actions: RailActions,
    private val calls: StateFlow<List<PhoneCall>>,
    private val callScreen: StateFlow<CallScreenEntry?>,
) {

    private val shownCount = MutableStateFlow(MAX_RAIL_APPS)
    private val order = MutableStateFlow<List<CarTask>>(emptyList())

    init {
        scope.launch { tasks.collect(state::onTasks) }
        scope.launch {
            combine(tasks, state.closedTaskIds, shownCount) { tasks, closed, shown ->
                    nextRailOrder(
                        order.value,
                        railOrder.taskIds.value,
                        withoutClosed(tasks, closed),
                        shown,
                    )
                }
                .collect(::onOrder)
        }
    }

    @Composable
    fun Content(layout: SystemUiLayout) {
        val context = LocalContext.current
        val apps by
            remember(context) {
                    railApps(context, order, carDensities, RAIL_ICON_SIZE)
                }
                .collectAsStateWithLifecycle(emptyList())
        val closingTaskId by state.closingTaskId.collectAsStateWithLifecycle()
        val closedTaskIds by state.closedTaskIds.collectAsStateWithLifecycle()
        val shownTasks by tasks.collectAsStateWithLifecycle()
        val phoneCalls by calls.collectAsStateWithLifecycle()
        val shownCallScreen by callScreen.collectAsStateWithLifecycle()
        Rail(
            side = layout.railSide,
            isDriverOnRight = layout.isDriverOnRight,
            carStatusBar = statusBar,
            isCallUnderWay = isCallUnderWay(phoneCalls),
            apps = apps.filter { it.task.taskId !in closedTaskIds },
            closingTaskId = closingTaskId,
            isAppInFront = shownTasks.frontTaskId != null || shownCallScreen != null,
            onButtonClick = actions::onAppsButton,
            onAppClick = { actions.onAppClick(it.task) },
            onAppLongClick = { actions.onAppLongClick(it.task) },
            onAppClose = { actions.onAppClose(it.task) },
            onCancelClose = { state.cancelClosing() },
            onStatusClick = actions::onStatusClick,
            onShownCount = { shownCount.value = it },
            modifier = Modifier.fillMaxSize(),
        )
    }

    private fun onOrder(next: List<CarTask>) {
        order.value = next
        railOrder.save(next.map { it.taskId })
    }
}
