package io.github.octoclonius.libreauto.projection.tasks

import io.github.octoclonius.libreauto.privileged.api.DisplayTask
import io.github.octoclonius.libreauto.privileged.api.IDisplayTaskListener
import io.github.octoclonius.libreauto.projection.display.CarDisplay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable data class CarTask(val taskId: Int, val packageName: String)

data class CarTasksState(val tasks: List<CarTask>, val frontTaskId: Int?) {
    companion object {
        val NONE = CarTasksState(emptyList(), null)
    }
}

class CarTasks
internal constructor(
    private val display: CarDisplay,
    private val scope: CoroutineScope,
    private val openTasks: OpenCarTasksRepository,
) {
    private var listener: IDisplayTaskListener? = null

    private val _state = MutableStateFlow(CarTasksState.NONE)
    val state: StateFlow<CarTasksState> = _state.asStateFlow()

    fun show(task: CarTask) {
        display.call("show the task ${task.taskId}") { it.showTask(task.taskId) }
    }

    fun close(task: CarTask) {
        display.call("close the task ${task.taskId}") { it.closeTask(task.taskId) }
    }

    internal suspend fun savedOpenTasks(): OpenTasks = openTasks.openTasks.first()

    internal fun listener(homePackage: String): IDisplayTaskListener {
        val created =
            object : IDisplayTaskListener.Stub() {
                override fun onTasks(tasks: Array<DisplayTask>) {
                    val reporting = this
                    scope.launch {
                        if (listener !== reporting) return@launch
                        val state = carTasks(tasks.toList(), homePackage)
                        _state.value = state
                        openTasks.save(state)
                    }
                }
            }
        scope.launch {
            listener = created
            _state.value = CarTasksState.NONE
        }
        return created
    }

    internal fun moveToPhone() {
        listener = null
        _state.value = CarTasksState.NONE
        display.call("move the car's tasks to the phone") { it.moveTasksToPhone() }
    }

    internal fun onReleased(released: IDisplayTaskListener) {
        scope.launch {
            if (listener !== released) return@launch
            listener = null
            _state.value = CarTasksState.NONE
        }
    }
}

internal fun carTasks(tasks: List<DisplayTask>, homePackage: String): CarTasksState {
    val front = tasks.firstOrNull()?.takeIf { it.packageName != homePackage }
    return CarTasksState(
        tasks.filter { it.packageName != homePackage }.map { CarTask(it.taskId, it.packageName) },
        front?.taskId,
    )
}
