package io.github.octoclonius.libreauto.systemui.rail

import android.content.Context
import io.github.octoclonius.libreauto.datastore.jsonDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer

internal class RailOrderRepository(context: Context, private val externalScope: CoroutineScope) {

    companion object {
        private const val NAME = "rail_order"
    }

    private val dataStore =
        jsonDataStore(context, NAME, ListSerializer(Int.serializer()), emptyList())

    val taskIds: Flow<List<Int>> = dataStore.data

    internal fun save(taskIds: List<Int>) {
        externalScope.launch { dataStore.updateData { taskIds } }
    }
}
