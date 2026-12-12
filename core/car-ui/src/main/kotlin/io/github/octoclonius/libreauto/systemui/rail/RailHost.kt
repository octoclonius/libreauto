package io.github.octoclonius.libreauto.systemui.rail

import androidx.compose.runtime.Composable
import io.github.octoclonius.libreauto.car.api.CarStatusBar
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.systemui.CarTasksState
import io.github.octoclonius.libreauto.systemui.SystemUiLayout
import io.github.octoclonius.libreauto.systemui.calls.PhoneCall
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

internal class RailHost(
    private val tasks: StateFlow<CarTasksState>,
    private val statusBar: CarStatusBar,
    private val carDensities: Flow<Int>,
    private val state: RailState,
    private val railOrder: RailOrderRepository,
    private val actions: RailActions,
    private val calls: StateFlow<List<PhoneCall>>,
    private val isCallScreenShown: StateFlow<Boolean>,
) {

    private val shownCount = MutableStateFlow(MAX_RAIL_APPS)
    private val order = MutableStateFlow<List<CarTask>>(emptyList())

    fun start(scope: CoroutineScope) {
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
        RailContent(
            layout,
            tasks,
            statusBar,
            carDensities,
            state,
            actions,
            order,
            calls,
            isCallScreenShown,
        ) { count ->
            shownCount.value = count
        }
    }

    private fun onOrder(next: List<CarTask>) {
        order.value = next
        railOrder.save(next.map { it.taskId })
    }
}
