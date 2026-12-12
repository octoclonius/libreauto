package io.github.octoclonius.libreauto.car.component

import android.content.Context
import android.content.pm.PackageManager
import android.os.Binder
import android.os.IBinder
import io.github.octoclonius.libreauto.car.api.LIBREAUTO_PACKAGE

internal fun Context.checkLibreAutoCaller(code: Int, component: String) {
    if (code != IBinder.INTERFACE_TRANSACTION && !isLibreAuto(Binder.getCallingUid())) {
        throw SecurityException("Only LibreAuto may call a $component")
    }
}

private fun Context.isLibreAuto(uid: Int): Boolean =
    try {
        packageManager.getPackageUid(LIBREAUTO_PACKAGE, 0) == uid
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
