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
internal data class OpenTasks(
    val tasks: List<SavedTask>,
    val frontTaskId: Int?,
    val clusterTaskId: Int? = null,
)

internal class OpenCarTasksRepository(
    context: Context,
    private val externalScope: CoroutineScope,
) {

    private companion object {
        const val NAME = "car_tasks"
    }

    private val dataStore =
        jsonDataStore(context, NAME, OpenTasks.serializer(), OpenTasks(emptyList(), null))

    val openTasks: Flow<OpenTasks> = dataStore.data.map { it.sanitized() }

    fun save(tasks: OpenTasks) {
        externalScope.launch { dataStore.updateData { tasks } }
    }
}

internal fun openTasks(state: CarTasksState, pendingClusterTaskId: Int?): OpenTasks =
    OpenTasks(
        state.tasks.map { SavedTask(it.taskId, it.packageName) },
        state.frontTaskId,
        state.tasks.firstOrNull { it.isOnCluster }?.taskId ?: pendingClusterTaskId,
    )

internal fun stillPending(
    clusterTaskId: Int?,
    state: CarTasksState,
    isClusterProjected: Boolean,
): Int? = clusterTaskId?.takeUnless { isClusterProjected || it == state.frontTaskId }

internal fun OpenTasks.sanitized(): OpenTasks {
    val distinct = tasks.distinctBy { it.taskId }
    fun saved(id: Int?): Int? = id?.takeIf { distinct.any { task -> task.taskId == it } }
    return OpenTasks(distinct, saved(frontTaskId), saved(clusterTaskId))
}
