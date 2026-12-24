package io.github.octoclonius.libreauto.privileged.calls

import android.app.AppOpsManager
import android.content.Context
import android.util.Log

internal class CallAccess(context: Context) {

    companion object {
        private const val TAG = "CallAccess"
        private const val OP_MANAGE_ONGOING_CALLS = AppOpsManager.OPSTR_MANAGE_ONGOING_CALLS
    }

    private val appOps = context.getSystemService(AppOpsManager::class.java)
    private val defaultMode = AppOpsManager.opToDefaultMode(OP_MANAGE_ONGOING_CALLS)

    fun allow(uid: Int, packageName: String): Boolean {
        val mode = appOps.checkOpRawNoThrow(OP_MANAGE_ONGOING_CALLS, uid, packageName, null)
        if (mode != defaultMode) {
            Log.i(TAG, "Kept $packageName's access to the phone's calls at mode $mode")
            return false
        }
        appOps.setMode(OP_MANAGE_ONGOING_CALLS, uid, packageName, AppOpsManager.MODE_ALLOWED)
        Log.i(TAG, "Allowed $packageName the phone's calls")
        return true
    }

    fun reset(uid: Int, packageName: String) {
        val mode = appOps.checkOpRawNoThrow(OP_MANAGE_ONGOING_CALLS, uid, packageName, null)
        if (mode != AppOpsManager.MODE_ALLOWED) {
            Log.i(TAG, "Kept $packageName's access to the phone's calls at mode $mode")
            return
        }
        appOps.setMode(OP_MANAGE_ONGOING_CALLS, uid, packageName, defaultMode)
        Log.i(TAG, "Reset $packageName's access to the phone's calls")
    }
}
