package io.github.octoclonius.libreauto.car.component

import android.os.RemoteException
import android.util.Log

private const val TAG = "CarComponent"

internal fun callLibreAuto(action: String, call: () -> Unit) {
    try {
        call()
    } catch (e: RemoteException) {
        Log.w(TAG, "LibreAuto didn't $action", e)
    }
}
