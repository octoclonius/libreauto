package io.github.octoclonius.libreauto.projection.roles

import android.app.PendingIntent
import android.os.Binder
import android.os.Parcel
import android.os.UserHandle
import android.util.Log
import android.view.KeyEvent
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.car.api.ICarSystemUiSession
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.projection.display.CarDisplays
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.roles.CarSystemUiRepository.CarSystemUi
import io.github.octoclonius.libreauto.projection.tasks.CarTasks
import java.io.Closeable

internal class CarSystemUiSession(
    private val displays: CarDisplays,
    private val tasks: CarTasks,
    private val privileged: PrivilegedServiceConnection,
    private val systemUi: CarSystemUi,
) : ICarSystemUiSession.Stub(), Closeable {

    companion object {
        private const val TAG = "CarSystemUiSession"
    }

    private val systemUiPackage = systemUi.service.packageName
    @Volatile private var isClosed = false

    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        if (code == INTERFACE_TRANSACTION) return super.onTransact(code, data, reply, flags)
        if (Binder.getCallingUid() != systemUi.uid) {
            throw SecurityException("Only the car system UI may call its session")
        }
        if (isClosed) {
            Log.w(TAG, "Refused the call $code: the car system UI's session ended")
            return true
        }
        return super.onTransact(code, data, reply, flags)
    }

    override fun close() {
        isClosed = true
    }

    override fun setProvidedInsets(requestId: Int, insets: ScreenInsets) {
        displays.systemUi.setProvidedInsets(requestId, insets)
    }

    override fun setTouchableRegions(regions: List<ScreenRect?>) {
        displays.systemUi.setTouchableRegions(regions.filterNotNull())
    }

    override fun showHome() {
        displays.car.showHome()
    }

    override fun toggleAllApps() {
        displays.car.toggleAllApps()
    }

    override fun sendBack() {
        displays.car.sendKey(KeyEvent.KEYCODE_BACK)
    }

    override fun showTask(taskId: Int) {
        carTask(taskId)?.let(tasks::show)
    }

    override fun showTaskOnCluster(taskId: Int) {
        carTask(taskId)?.let(tasks::showOnCluster)
    }

    override fun closeTask(taskId: Int) {
        carTask(taskId)?.let(tasks::close)
    }

    override fun showActivity(activity: PendingIntent) {
        displays.car.showActivity(activity)
    }

    override fun focusCarDisplay() {
        displays.car.focus()
    }

    override fun setPhoneSetting(setting: Int, isOn: Boolean) {
        privileged.call("change the setting $setting") {
            it.setPhoneSetting(systemUiPackage, setting, isOn)
        }
    }

    override fun onNotificationClick(key: String) {
        privileged.call("report a notification click") {
            it.onNotificationClick(systemUiPackage, key)
        }
    }

    override fun onNotificationClear(
        packageName: String,
        user: UserHandle,
        key: String,
        isHeadsUp: Boolean,
    ) {
        privileged.call("dismiss the notification $key") {
            it.onNotificationClear(systemUiPackage, packageName, user, key, isHeadsUp)
        }
    }

    override fun onNotificationDirectReplied(key: String) {
        privileged.call("report a notification direct reply") {
            it.onNotificationDirectReplied(systemUiPackage, key)
        }
    }

    private fun carTask(taskId: Int): CarTask? {
        val task = tasks.state.value.tasks.firstOrNull { it.taskId == taskId }
        if (task == null) Log.w(TAG, "Refused the task $taskId: it isn't on the car")
        return task
    }
}
