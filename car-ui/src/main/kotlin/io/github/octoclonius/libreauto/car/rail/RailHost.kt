package io.github.octoclonius.libreauto.car.rail

import android.content.Context
import io.github.octoclonius.libreauto.car.CarDisplayWindow
import io.github.octoclonius.libreauto.car.showCarDisplayWindow
import io.github.octoclonius.libreauto.projection.CarSession
import io.github.octoclonius.libreauto.projection.calls.PhoneCall
import io.github.octoclonius.libreauto.projection.display.RailDisplayState
import io.github.octoclonius.libreauto.projection.tasks.CarTask
import java.io.Closeable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

internal class RailHost(
    context: Context,
    private val session: CarSession,
    private val state: RailState,
    private val railOrder: RailOrderRepository,
    private val actions: RailActions,
    private val calls: StateFlow<List<PhoneCall>>,
    private val isCallScreenShown: StateFlow<Boolean>,
) : Closeable {

    private val context = context.applicationContext
    private val shownCount = MutableStateFlow(MAX_RAIL_APPS)
    private val order = MutableStateFlow<List<CarTask>>(emptyList())
    private var window: CarDisplayWindow? = null

    fun start(scope: CoroutineScope) {
        val display = session.displays.rail
        val carTasks = session.tasks
        scope.launch { display.state.collect(::show) }
        scope.launch { display.input.touches.collect { window?.dispatchTouchEvent(it) } }
        scope.launch { display.input.outsideTouches.captured.collect { state.cancelClosing() } }
        scope.launch {
            state.closingTaskId.collect { display.input.outsideTouches.setCapturing(it != null) }
        }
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

    override fun close() {
        window?.dismiss()
        window = null
    }

    private fun onOrder(next: List<CarTask>) {
        order.value = next
        railOrder.save(next.map { it.taskId })
    }

    private fun show(rail: RailDisplayState?) {
        window?.dismiss()
        window = null
        if (rail == null) return
        window =
            showCarDisplayWindow(context, rail.id, "rail", isTranslucent = false) {
                RailContent(
                    rail,
                    session,
                    state,
                    actions,
                    order,
                    calls,
                    isCallScreenShown,
                ) {
                    shownCount.value = it
                }
            }
    }
}
