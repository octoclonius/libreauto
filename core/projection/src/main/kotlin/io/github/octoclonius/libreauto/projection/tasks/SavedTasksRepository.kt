package io.github.octoclonius.libreauto.projection.tasks

import android.content.Context
import io.github.octoclonius.libreauto.datastore.jsonDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

internal class SavedTasksRepository(
    context: Context,
    private val externalScope: CoroutineScope,
) {

    companion object {
        private const val NAME = "saved_tasks"
    }

    private val dataStore =
        jsonDataStore(context, NAME, SavedTasks.serializer(), SavedTasks(emptyList(), null))

    val tasks: Flow<SavedTasks> = dataStore.data

    fun save(tasks: SavedTasks) {
        externalScope.launch { dataStore.updateData { tasks } }
    }
}
