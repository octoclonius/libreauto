package io.github.octoclonius.libreauto.privileged.calls

import android.content.Context
import android.os.PowerManager
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import io.github.octoclonius.libreauto.privileged.SystemServices
import io.github.octoclonius.libreauto.privileged.containedCall
import java.io.Closeable
import java.util.concurrent.Executor

internal class FullScreenCalls(context: Context, private val onRinging: () -> Unit) : Closeable {

    private companion object {
        const val TAG = "FullScreenCalls"
    }

    private val telephonyManager by lazy { SystemServices.telephonyManager(context) }
    private val windowManager = SystemServices.windowManager()
    private val powerManager = context.getSystemService(PowerManager::class.java)

    private val callback =
        object : TelephonyCallback(), TelephonyCallback.CallStateListener {
            override fun onCallStateChanged(state: Int) {
                if (state != TelephonyManager.CALL_STATE_RINGING) return
                containedCall(TAG, "Handling a ringing call") {
                    if (isPhoneAsleepOrLocked()) onRinging()
                }
            }
        }

    fun start(executor: Executor) {
        telephonyManager.registerTelephonyCallback(executor, callback)
    }

    override fun close() {
        telephonyManager.unregisterTelephonyCallback(callback)
    }

    private fun isPhoneAsleepOrLocked(): Boolean =
        !powerManager.isInteractive || windowManager.isKeyguardLocked
}
