package io.github.octoclonius.libreauto.triggers

import android.content.ComponentCallbacks
import android.content.Context
import android.content.res.Configuration
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

fun configurationTriggers(context: Context): Flow<Unit> = callbackFlow {
    val callbacks =
        object : ComponentCallbacks {
            override fun onConfigurationChanged(configuration: Configuration) {
                trySend(Unit)
            }

            @Deprecated("Deprecated in Java") override fun onLowMemory() {}
        }
    context.registerComponentCallbacks(callbacks)
    trySend(Unit)
    awaitClose { context.unregisterComponentCallbacks(callbacks) }
}
