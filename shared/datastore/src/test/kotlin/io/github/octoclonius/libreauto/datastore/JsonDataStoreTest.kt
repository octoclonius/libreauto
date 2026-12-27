package io.github.octoclonius.libreauto.datastore

import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import java.io.File
import java.io.IOException
import java.io.OutputStream
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.builtins.serializer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class JsonDataStoreTest {

    @Test
    fun aFullStorageKeepsTheLastSavedValue(@TempDir folder: File) = runBlocking {
        var isFull = false
        var failedSaves = 0
        val dataStore =
            JsonDataStore(
                DataStoreFactory.create(
                    serializer = FillableSerializer { isFull },
                    produceFile = { folder.resolve("number.json") },
                ),
                onSaveFailed = { failedSaves++ },
            )

        dataStore.updateData { 1 }
        val values = async(start = CoroutineStart.UNDISPATCHED) { dataStore.data.take(2).toList() }
        isFull = true
        assertEquals(1, dataStore.updateData { 2 })
        assertEquals(1, dataStore.data.first())
        assertEquals(1, failedSaves)

        isFull = false
        assertEquals(4, dataStore.updateData { it + 3 })
        assertEquals(1, failedSaves)
        assertEquals(listOf(1, 4), values.await())
    }

    private class FillableSerializer(private val isFull: () -> Boolean) :
        Serializer<Int> by JsonSerializer(Int.serializer(), 0) {

        override suspend fun writeTo(t: Int, output: OutputStream) {
            if (isFull()) throw IOException("No space left on device")
            output.write(t.toString().encodeToByteArray())
        }
    }
}
