package io.github.octoclonius.libreauto.privileged

import android.os.Binder
import android.os.IBinder
import android.os.Process
import android.util.Log
import eu.darken.porter.protocol.PorterProtocol

internal fun isCallerAllowed(code: Int, callingUid: Int, appUid: Int, serviceUid: Int): Boolean =
    when (code) {
        PorterProtocol.USER_SERVICE_TRANSACTION_destroy -> callingUid == serviceUid
        else -> isAppCallAllowed(code, callingUid, appUid, serviceUid)
    }

internal fun isAppCallAllowed(code: Int, callingUid: Int, appUid: Int, serviceUid: Int): Boolean =
    when (code) {
        IBinder.INTERFACE_TRANSACTION -> callingUid == serviceUid || callingUid == appUid
        else -> callingUid == appUid
    }

internal fun checkCaller(tag: String, code: Int, isAllowed: (callingUid: Int) -> Boolean) {
    val caller = Binder.getCallingUid()
    if (isAllowed(caller)) return
    Log.w(tag, "Refused the call $code from uid $caller")
    throw SecurityException("The uid $caller may not make the call $code")
}

internal fun checkAppCaller(tag: String, code: Int, appUid: Int) {
    checkCaller(tag, code) { isAppCallAllowed(code, it, appUid, Process.myUid()) }
}
