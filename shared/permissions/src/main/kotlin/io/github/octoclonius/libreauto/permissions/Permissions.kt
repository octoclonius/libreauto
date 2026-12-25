package io.github.octoclonius.libreauto.permissions

import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

fun Context.isGranted(permission: String): Boolean =
    checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

fun permissionTriggers(context: Context, vararg permissions: String): Flow<Unit> = callbackFlow {
    val appOps = context.getSystemService(AppOpsManager::class.java)
    val listener = AppOpsManager.OnOpChangedListener { _, _ -> trySend(Unit) }
    for (permission in permissions) {
        val op = checkNotNull(AppOpsManager.permissionToOp(permission)) { permission }
        appOps.startWatchingMode(op, context.packageName, listener)
    }
    trySend(Unit)
    awaitClose { appOps.stopWatchingMode(listener) }
}
