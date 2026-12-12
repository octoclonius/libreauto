package io.github.octoclonius.libreauto.projection

import android.os.IInterface
import android.os.RemoteException
import android.util.Log

private const val TAG = "BinderCall"

internal fun <B : IInterface, T> B.call(peer: String, action: String, block: (B) -> T): T? =
    try {
        block(this)
    } catch (e: RemoteException) {
        Log.w(TAG, "$peer didn't $action", e)
        null
    } catch (e: RuntimeException) {
        Log.w(TAG, "$peer refused to $action", e)
        null
    }
