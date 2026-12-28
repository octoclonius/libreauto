package io.github.octoclonius.libreauto.systemui.rail

import android.content.Context
import io.github.octoclonius.libreauto.car.api.CarStatusBar
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.systemui.CarTasksState
import io.github.octoclonius.libreauto.systemui.calls.CallScreenEntry
import io.github.octoclonius.libreauto.systemui.calls.PhoneCall
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class RailUiState(
    val apps: List<RailApp> = emptyList(),
    val closingTaskId: Int? = null,
    val isAppInFront: Boolean = false,
)

internal data class RailStatus(
    val clock: String? = null,
    val wifiLevel: Int? = null,
    val cellular: Cellular? = null,
    val battery: BatteryState? = null,
    val isCallUnderWay: Boolean = false,
)

internal class RailState(
    context: Context,
    scope: CoroutineScope,
    tasks: StateFlow<CarTasksState>,
    carDensities: Flow<Int>,
    private val railOrder: RailOrderRepository,
    calls: StateFlow<List<PhoneCall>>,
    callScreen: StateFlow<CallScreenEntry?>,
    carStatusBar: CarStatusBar,
) {

    private val shownCount = MutableStateFlow(MAX_RAIL_APPS)
    private val order = MutableStateFlow<List<CarTask>>(emptyList())
    private val closedTaskIds = MutableStateFlow<Set<Int>>(emptySet())
    private val _closingTaskId = MutableStateFlow<Int?>(null)
    val closingTaskId: StateFlow<Int?> = _closingTaskId.asStateFlow()

    val uiState: StateFlow<RailUiState> =
        combine(
                combine(railApps(context, order, carDensities, RAIL_ICON_SIZE), closedTaskIds) {
                    apps,
                    closed ->
                    apps.filter { it.task.taskId !in closed }
                },
                closingTaskId,
                combine(tasks, callScreen) { state, shown -> state.isAppInFront || shown != null },
                ::RailUiState,
            )
            .stateIn(scope, SharingStarted.Eagerly, RailUiState())

    val status: StateFlow<RailStatus> =
        combine(
                phoneClock(context),
                phoneWifiLevel(context),
                phoneCellular(context),
                phoneBattery(context),
                calls.map(::isCallUnderWay),
            ) { clock, wifiLevel, cellular, battery, isCallUnderWay ->
                RailStatus(
                    clock,
                    wifiLevel,
                    cellular.takeUnless { carStatusBar.isPhoneSignalShown },
                    battery.takeUnless { carStatusBar.isBatteryShown },
                    isCallUnderWay,
                )
            }
            .stateIn(scope, SharingStarted.Eagerly, RailStatus())

    init {
        scope.launch { tasks.collect(::onTasks) }
        scope.launch {
            var saved = railOrder.taskIds.first()
            combine(tasks, closedTaskIds, shownCount, ::Triple).collect { (state, closed, shown) ->
                val next = railOrder(saved, withoutClosed(state, closed), shown)
                order.value = next
                if (next.isNotEmpty()) {
                    saved = next.map { it.taskId }
                    railOrder.save(saved)
                }
            }
        }
    }

    fun startClosing(taskId: Int) {
        _closingTaskId.value = taskId
    }

    fun cancelClosing(): Boolean = _closingTaskId.getAndUpdate { null } != null

    fun onClosed(taskId: Int) {
        closedTaskIds.update { it + taskId }
        _closingTaskId.value = null
    }

    fun onShownCount(count: Int) {
        shownCount.value = count
    }

    private fun onTasks(state: CarTasksState) {
        val open = state.tasks.mapTo(HashSet()) { it.taskId }
        _closingTaskId.update { it?.takeIf { id -> id in open } }
        closedTaskIds.update { closed -> closed.filterTo(HashSet()) { it in open } }
    }
}
