package io.github.octoclonius.libreauto.triggers

import android.content.ContentResolver
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

fun globalSettingTriggers(resolver: ContentResolver, name: String): Flow<Unit> =
    contentTriggers(resolver, Settings.Global.getUriFor(name))

fun contentTriggers(resolver: ContentResolver, uri: Uri): Flow<Unit> = callbackFlow {
    val observer =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
    resolver.registerContentObserver(uri, true, observer)
    trySend(Unit)
    awaitClose { resolver.unregisterContentObserver(observer) }
}
