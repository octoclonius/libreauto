package io.github.octoclonius.libreauto.projection.tasks

import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.privileged.api.DisplayTask
import io.github.octoclonius.libreauto.privileged.api.IDisplayTaskListener
import io.github.octoclonius.libreauto.privileged.api.frontOnCar
import io.github.octoclonius.libreauto.projection.display.CarDisplay
import io.github.octoclonius.libreauto.projection.display.ClusterVideoFocus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal data class CarTasksState(val tasks: List<CarTask>, val frontTaskId: Int?) {
    companion object {
        val NONE = CarTasksState(emptyList(), null)
    }
}

internal class CarTasks(
    private val display: CarDisplay,
    private val clusterVideoFocus: ClusterVideoFocus,
    private val scope: CoroutineScope,
    private val openTasks: OpenCarTasksRepository,
    val systemUiPackage: String,
) {
    private var listener: IDisplayTaskListener? = null
    private var pendingClusterTaskId: Int? = null

    private val _state = MutableStateFlow(CarTasksState.NONE)
    val state: StateFlow<CarTasksState> = _state.asStateFlow()

    fun show(task: CarTask) {
        display.call("show the task ${task.taskId}") { it.showTask(task.taskId) }
    }

    fun showOnCluster(task: CarTask) {
        display.call("show the task ${task.taskId} on the cluster") {
            it.showTaskOnCluster(task.taskId)
        }
    }

    fun close(task: CarTask) {
        display.call("close the task ${task.taskId}") { it.closeTask(task.taskId) }
    }

    suspend fun savedOpenTasks(): OpenTasks = openTasks.openTasks.first()

    fun listener(homePackage: String, remembered: OpenTasks): IDisplayTaskListener {
        val created =
            object : IDisplayTaskListener.Stub() {
                override fun onTasks(tasks: Array<DisplayTask>) {
                    val reporting = this
                    scope.launch {
                        if (listener !== reporting) return@launch
                        val state = carTasks(tasks.toList(), homePackage, systemUiPackage)
                        _state.value = state
                        pendingClusterTaskId =
                            stillPending(
                                pendingClusterTaskId,
                                state,
                                clusterVideoFocus.isProjected.value,
                            )
                        openTasks.save(openTasks(state, pendingClusterTaskId))
                    }
                }
            }
        scope.launch {
            listener = created
            pendingClusterTaskId = remembered.clusterTaskId
            _state.value = CarTasksState.NONE
        }
        return created
    }

    fun moveToPhone() {
        listener = null
        _state.value = CarTasksState.NONE
        display.call("move the car's tasks to the phone") { it.moveTasksToPhone() }
    }

    fun onReleased(released: IDisplayTaskListener) {
        scope.launch {
            if (listener !== released) return@launch
            listener = null
            _state.value = CarTasksState.NONE
        }
    }
}

internal fun carTasks(
    tasks: List<DisplayTask>,
    homePackage: String,
    systemUiPackage: String,
): CarTasksState {
    val front =
        tasks.frontOnCar(homePackage, systemUiPackage)?.takeIf { it.packageName != homePackage }
    return CarTasksState(
        tasks
            .filter {
                it.packageName != homePackage &&
                    it.packageName != systemUiPackage &&
                    !it.isExcludedFromRecents
            }
            .map { CarTask(it.taskId, it.packageName, it.isOnCluster) },
        front?.taskId,
    )
}
