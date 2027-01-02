package io.github.octoclonius.libreauto.projection.roles

import android.os.Binder
import android.os.IBinder

internal fun checkComponentCaller(code: Int, uid: Int, component: String) {
    if (code != IBinder.INTERFACE_TRANSACTION && Binder.getCallingUid() != uid) {
        throw SecurityException("Only the $component may call its session")
    }
}
