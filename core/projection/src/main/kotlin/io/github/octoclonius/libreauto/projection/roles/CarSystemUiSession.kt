package io.github.octoclonius.libreauto.projection.roles

import android.app.PendingIntent
import android.os.Parcel
import android.os.UserHandle
import android.util.Log
import android.view.KeyEvent
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.car.api.ICarSystemUiSession
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.projection.display.AppsLayout
import io.github.octoclonius.libreauto.projection.display.CarDisplays
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.tasks.CarTasks
import java.io.Closeable

internal class CarSystemUiSession(
    private val displays: CarDisplays,
    private val tasks: CarTasks,
    private val launcher: CarLauncherConnection,
    private val privileged: PrivilegedServiceConnection,
    private val systemUi: CarSystemUi,
    private val onShowCarScreen: () -> Unit,
    private val onCarDisplayFocused: (requestId: Int) -> Unit,
) : ICarSystemUiSession.Stub(), Closeable {

    companion object {
        private const val TAG = "CarSystemUiSession"
    }

    private val systemUiPackage = systemUi.service.packageName
    @Volatile private var isClosed = false

    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        checkComponentCaller(code, systemUi.uid, "car system UI")
        if (isClosed) {
            Log.w(TAG, "Refused the call $code: the car system UI's session ended")
            return true
        }
        return super.onTransact(code, data, reply, flags)
    }

    override fun close() {
        isClosed = true
    }

    override fun setAppsLayout(requestId: Int, providedInsets: ScreenInsets, densityDpi: Int) {
        displays.systemUi.setAppsLayout(requestId, AppsLayout(providedInsets, densityDpi))
    }

    override fun setTouchableRegions(regions: List<ScreenRect?>) {
        displays.systemUi.setTouchableRegions(regions.filterNotNull())
    }

    override fun showHome() {
        displays.car.showHome()
    }

    override fun openAllApps() {
        displays.car.openAllApps()
    }

    override fun closeAllApps() {
        launcher.closeAllApps()
    }

    override fun showCarScreen() {
        onShowCarScreen()
    }

    override fun sendBack() {
        displays.car.sendKey(KeyEvent.KEYCODE_BACK)
    }

    override fun showTask(taskId: Int) {
        carTask(taskId)?.let(tasks::show)
    }

    override fun stackTask(taskId: Int) {
        carTask(taskId)?.let(tasks::stack)
    }

    override fun stackTaskOnCluster(taskId: Int) {
        carTask(taskId)?.let(tasks::stackOnCluster)
    }

    override fun moveTaskToBack(taskId: Int) {
        carTask(taskId)?.let(tasks::moveToBack)
    }

    override fun closeTask(taskId: Int) {
        carTask(taskId)?.let(tasks::close)
    }

    override fun showActivity(activity: PendingIntent) {
        displays.car.showActivity(activity)
    }

    override fun focusCarDisplay(requestId: Int) {
        displays.car.focus()
        onCarDisplayFocused(requestId)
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

    override fun onNotificationClear(packageName: String, user: UserHandle, key: String) {
        privileged.call("dismiss the notification $key") {
            it.onNotificationClear(systemUiPackage, packageName, user, key)
        }
    }

    private fun carTask(taskId: Int): CarTask? {
        val task = tasks.state.value.tasks.firstOrNull { it.taskId == taskId }
        if (task == null) Log.w(TAG, "Refused the task $taskId: it isn't on the car")
        return task
    }
}
