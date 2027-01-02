package io.github.octoclonius.libreauto.projection.tasks

import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.privileged.api.DisplayTask
import io.github.octoclonius.libreauto.privileged.api.IDisplayTaskListener
import io.github.octoclonius.libreauto.privileged.api.NO_TASK
import io.github.octoclonius.libreauto.privileged.api.apps
import io.github.octoclonius.libreauto.privileged.api.frontOnCar
import io.github.octoclonius.libreauto.projection.display.CarDisplay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal data class CarTasksState(
    val tasks: List<CarTask>,
    val isAppInFront: Boolean,
    val isHomeStarted: Boolean = false,
) {
    companion object {
        val NONE = CarTasksState(emptyList(), isAppInFront = false)
    }
}

internal class CarTasks(
    private val display: CarDisplay,
    private val scope: CoroutineScope,
    private val savedTasks: SavedTasksRepository,
    val systemUiPackage: String,
) {
    private var listener: IDisplayTaskListener? = null

    private val _state = MutableStateFlow(CarTasksState.NONE)
    val state: StateFlow<CarTasksState> = _state.asStateFlow()

    fun show(task: CarTask) {
        display.call("show the task ${task.taskId}") { it.showTask(task.taskId) }
    }

    fun stack(task: CarTask) {
        display.call("stack the task ${task.taskId}") { it.stackTask(task.taskId) }
    }

    fun stackOnCluster(task: CarTask) {
        display.call("stack the task ${task.taskId} on the cluster") {
            it.stackTaskOnCluster(task.taskId)
        }
    }

    fun moveToBack(task: CarTask) {
        display.call("move the task ${task.taskId} to the back") { it.moveTaskToBack(task.taskId) }
    }

    fun close(task: CarTask) {
        display.call("close the task ${task.taskId}") { it.closeTask(task.taskId) }
    }

    suspend fun savedTasks(): SavedTasks = savedTasks.tasks.first()

    fun listener(): IDisplayTaskListener {
        val homePackage = display.home.component.packageName
        val created =
            object : IDisplayTaskListener.Stub() {
                override fun onTasks(tasks: Array<DisplayTask>, pendingClusterTaskId: Int) {
                    val reporting = this
                    scope.launch {
                        if (listener !== reporting) return@launch
                        val state = carTasks(tasks.toList(), homePackage, systemUiPackage)
                        _state.value = state
                        savedTasks.save(
                            savedTasks(state, pendingClusterTaskId.takeIf { it != NO_TASK })
                        )
                    }
                }
            }
        scope.launch {
            listener = created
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
        tasks.apps(homePackage, systemUiPackage).map {
            CarTask(it.taskId, it.packageName, it.uid, it.isOnCluster, it.taskId == front?.taskId)
        },
        isAppInFront = front != null,
        isHomeStarted = tasks.any { it.packageName == homePackage },
    )
}
