package io.github.octoclonius.libreauto.projection.tasks

import android.content.Context
import io.github.octoclonius.libreauto.datastore.jsonDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable internal data class SavedTask(val taskId: Int, val packageName: String)

@Serializable
internal data class SavedTasks(
    val tasks: List<SavedTask>,
    val frontTaskId: Int?,
    val clusterTaskId: Int? = null,
)

internal class SavedTasksRepository(
    context: Context,
    private val externalScope: CoroutineScope,
) {

    companion object {
        private const val NAME = "saved_tasks"
    }

    private val dataStore =
        jsonDataStore(context, NAME, SavedTasks.serializer(), SavedTasks(emptyList(), null))

    val tasks: Flow<SavedTasks> = dataStore.data.map { it.sanitized() }

    fun save(tasks: SavedTasks) {
        externalScope.launch { dataStore.updateData { tasks } }
    }
}

internal fun savedTasks(state: CarTasksState, pendingClusterTaskId: Int?): SavedTasks =
    SavedTasks(
        state.tasks.map { SavedTask(it.taskId, it.packageName) },
        state.tasks.firstOrNull { it.isInFront }?.taskId,
        state.tasks.firstOrNull { it.isOnCluster }?.taskId ?: pendingClusterTaskId,
    )

internal fun SavedTasks.sanitized(): SavedTasks {
    val distinct = tasks.distinctBy { it.taskId }
    fun saved(id: Int?): Int? = id?.takeIf { distinct.any { task -> task.taskId == it } }
    return SavedTasks(distinct, saved(frontTaskId), saved(clusterTaskId))
}
