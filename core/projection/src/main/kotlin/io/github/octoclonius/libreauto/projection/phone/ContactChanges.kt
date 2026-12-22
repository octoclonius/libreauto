package io.github.octoclonius.libreauto.projection.phone

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

internal fun contactChanges(resolver: ContentResolver): Flow<Unit> = callbackFlow {
    val observer =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
    resolver.registerContentObserver(ContactsContract.AUTHORITY_URI, true, observer)
    awaitClose { resolver.unregisterContentObserver(observer) }
}
    .conflate()
