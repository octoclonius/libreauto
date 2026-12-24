package io.github.octoclonius.libreauto.car.component

import android.app.PendingIntent
import android.os.RemoteException
import android.os.UserHandle
import android.util.Log
import io.github.octoclonius.libreauto.car.api.ICarSystemUiSession
import io.github.octoclonius.libreauto.car.api.ScreenRect

class CarSystemUiSession internal constructor(private val session: ICarSystemUiSession) {

    private companion object {
        const val TAG = "CarSystemUiSession"
    }

    fun setTouchableRegions(regions: List<ScreenRect>) {
        call("take the touchable regions") { it.setTouchableRegions(regions) }
    }

    fun showHome() {
        call("show the home") { it.showHome() }
    }

    fun showAllApps() {
        call("show all apps") { it.showAllApps() }
    }

    fun sendBack() {
        call("send BACK") { it.sendBack() }
    }

    fun showTask(taskId: Int) {
        call("show the task $taskId") { it.showTask(taskId) }
    }

    fun showTaskOnCluster(taskId: Int) {
        call("show the task $taskId on the cluster") { it.showTaskOnCluster(taskId) }
    }

    fun closeTask(taskId: Int) {
        call("close the task $taskId") { it.closeTask(taskId) }
    }

    fun showActivity(activity: PendingIntent) {
        call("show an activity") { it.showActivity(activity) }
    }

    fun focusCarDisplay() {
        call("focus the car display") { it.focusCarDisplay() }
    }

    fun setPhoneSetting(setting: Int, isOn: Boolean) {
        call("set the phone setting $setting") { it.setPhoneSetting(setting, isOn) }
    }

    fun onNotificationClick(key: String, rank: Int, count: Int) {
        call("take a notification click") { it.onNotificationClick(key, rank, count) }
    }

    fun onNotificationClear(
        packageName: String,
        user: UserHandle,
        key: String,
        isHeadsUp: Boolean,
        rank: Int,
        count: Int,
    ) {
        call("take a notification clear") {
            it.onNotificationClear(packageName, user, key, isHeadsUp, rank, count)
        }
    }

    fun onNotificationDirectReplied(key: String) {
        call("take a notification direct reply") { it.onNotificationDirectReplied(key) }
    }

    private fun call(action: String, block: (ICarSystemUiSession) -> Unit) {
        try {
            block(session)
        } catch (e: RemoteException) {
            Log.w(TAG, "LibreAuto didn't $action", e)
        }
    }
}
