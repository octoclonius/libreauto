package io.github.octoclonius.libreauto.triggers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

fun broadcastTriggers(context: Context, vararg actions: String): Flow<Unit> =
    broadcastTriggers(context, IntentFilter().apply { actions.forEach(::addAction) })

fun packageTriggers(context: Context): Flow<Unit> =
    broadcastTriggers(
        context,
        IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_DATA_CLEARED)
            addDataScheme("package")
        },
    ) { intent ->
        val isUpdating =
            intent.action == Intent.ACTION_PACKAGE_REMOVED &&
                intent.getBooleanExtra(Intent.EXTRA_REPLACING, false) &&
                !intent.getBooleanExtra(Intent.EXTRA_ARCHIVAL, false)
        !isUpdating
    }

private fun broadcastTriggers(
    context: Context,
    filter: IntentFilter,
    isTrigger: (Intent) -> Boolean = { true },
): Flow<Unit> = callbackFlow {
    val receiver =
        object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (isTrigger(intent)) trySend(Unit)
            }
        }
    context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
    trySend(Unit)
    awaitClose { context.unregisterReceiver(receiver) }
}
