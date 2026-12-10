package io.github.octoclonius.libreauto.car.rail

import androidx.compose.runtime.Composable
import io.github.octoclonius.libreauto.projection.CarSession
import io.github.octoclonius.libreauto.projection.calls.PhoneCall
import io.github.octoclonius.libreauto.projection.display.SystemUiLayout
import io.github.octoclonius.libreauto.projection.tasks.CarTask
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

internal class RailHost(
    private val session: CarSession,
    private val state: RailState,
    private val railOrder: RailOrderRepository,
    private val actions: RailActions,
    private val calls: StateFlow<List<PhoneCall>>,
    private val isCallScreenShown: StateFlow<Boolean>,
) {

    private val shownCount = MutableStateFlow(MAX_RAIL_APPS)
    private val order = MutableStateFlow<List<CarTask>>(emptyList())

    fun start(scope: CoroutineScope) {
        val carTasks = session.tasks
        scope.launch { carTasks.state.collect(state::onTasks) }
        scope.launch {
            combine(carTasks.state, state.closedTaskIds, shownCount) { tasks, closed, shown ->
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
        RailContent(layout, session, state, actions, order, calls, isCallScreenShown) { count ->
            shownCount.value = count
        }
    }

    private fun onOrder(next: List<CarTask>) {
        order.value = next
        railOrder.save(next.map { it.taskId })
    }
}
