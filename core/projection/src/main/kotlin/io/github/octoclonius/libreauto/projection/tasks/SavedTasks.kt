package io.github.octoclonius.libreauto.projection.tasks

import kotlinx.serialization.Serializable

@Serializable internal data class SavedTask(val taskId: Int, val packageName: String)

@Serializable
internal data class SavedTasks(
    val tasks: List<SavedTask>,
    val frontTaskId: Int?,
    val clusterTaskId: Int? = null,
)

internal fun savedTasks(state: CarTasksState, pendingClusterTaskId: Int?): SavedTasks =
    SavedTasks(
        state.tasks.map { SavedTask(it.taskId, it.packageName) },
        state.tasks.firstOrNull { it.isInFront }?.taskId,
        state.tasks.firstOrNull { it.isOnCluster }?.taskId ?: pendingClusterTaskId,
    )
