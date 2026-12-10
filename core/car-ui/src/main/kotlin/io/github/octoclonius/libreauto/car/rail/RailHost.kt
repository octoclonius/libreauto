package io.github.octoclonius.libreauto.car.rail

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.octoclonius.libreauto.car.CarPresentation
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

    private val shownCount = MutableStateFlow(MAX_RAIL_APPS)
    private val order = MutableStateFlow<List<CarTask>>(emptyList())
    private val presentation =
        CarPresentation(context, "rail", isTranslucent = false) {
            val rail by session.displays.rail.state.collectAsStateWithLifecycle()
            rail?.let {
                RailContent(it, session, state, actions, order, calls, isCallScreenShown) { count ->
                    shownCount.value = count
                }
            }
        }

    fun start(scope: CoroutineScope) {
        val display = session.displays.rail
        val carTasks = session.tasks
        scope.launch { display.state.collect(::show) }
        scope.launch { display.input.touches.collect(presentation::dispatchTouchEvent) }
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
        presentation.close()
    }

    private fun onOrder(next: List<CarTask>) {
        order.value = next
        railOrder.save(next.map { it.taskId })
    }

    private fun show(rail: RailDisplayState?) {
        if (rail == null) {
            presentation.close()
        } else {
            presentation.show(rail.surface, rail.width, rail.height, rail.densityDpi)
        }
    }
}
