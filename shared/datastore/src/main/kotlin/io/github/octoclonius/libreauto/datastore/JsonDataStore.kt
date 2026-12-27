package io.github.octoclonius.libreauto.datastore

import android.content.Context
import android.util.Log
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

private const val TAG = "JsonDataStore"

fun <T> jsonDataStore(
    context: Context,
    name: String,
    serializer: KSerializer<T>,
    defaultValue: T,
): DataStore<T> =
    JsonDataStore(
        DataStoreFactory.create(
            serializer = JsonSerializer(serializer, defaultValue),
            corruptionHandler = ReplaceFileCorruptionHandler { defaultValue },
            produceFile = { context.dataStoreFile("$name.json") },
        ),
        onSaveFailed = { Log.e(TAG, "Couldn't save $name", it) },
    )

internal class JsonDataStore<T>(
    private val dataStore: DataStore<T>,
    private val onSaveFailed: (IOException) -> Unit,
) : DataStore<T> {

    override val data: Flow<T> = dataStore.data.distinctUntilChanged()

    override suspend fun updateData(transform: suspend (t: T) -> T): T =
        try {
            dataStore.updateData(transform)
        } catch (e: IOException) {
            onSaveFailed(e)
            data.first()
        }
}

class JsonSerializer<T>(
    private val serializer: KSerializer<T>,
    override val defaultValue: T,
) : Serializer<T> {

    override suspend fun readFrom(input: InputStream): T =
        try {
            Json.decodeFromString(serializer, input.readBytes().decodeToString())
        } catch (e: SerializationException) {
            throw CorruptionException("Unreadable saved data", e)
        }

    override suspend fun writeTo(t: T, output: OutputStream) {
        output.write(Json.encodeToString(serializer, t).encodeToByteArray())
    }
}
