package io.github.octoclonius.libreauto.car.component

import android.app.PendingIntent
import android.content.Context
import android.os.RemoteException
import android.os.UserHandle
import android.util.Log
import android.view.MotionEvent
import android.view.Surface
import android.view.View
import androidx.annotation.MainThread
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.CarStatusBar
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.car.api.ICarSystemUiSession
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect

class CarSystemUiSessionParameters
internal constructor(
    internal val session: ICarSystemUiSession,
    internal val statusBar: CarStatusBar,
)

abstract class CarSystemUiSession(parameters: CarSystemUiSessionParameters) {

    companion object {
        private const val TAG = "CarSystemUiSession"
    }

    val statusBar: CarStatusBar = parameters.statusBar

    private val session = parameters.session
    private var presentation: CarPresentation? = null

    @MainThread open fun onLayoutChanged(geometry: CarGeometry, apps: ScreenRect) {}

    @MainThread abstract fun onCreateView(context: Context): View

    @MainThread open fun onDestroyView() {}

    @MainThread open fun onBack(): Boolean = false

    @MainThread open fun onTasksChanged(tasks: List<CarTask>, isAppInFront: Boolean) {}

    @MainThread open fun onClusterProjectionChanged(isProjected: Boolean) {}

    @MainThread open fun onCloseSystemDialogs() {}

    @MainThread open fun onShowInCallScreen() {}

    @MainThread open fun onDestroy() {}

    fun setTouchableRegions(regions: List<ScreenRect>) {
        call("take the touchable regions") { it.setTouchableRegions(regions) }
    }

    fun showHome() {
        call("show the home") { it.showHome() }
    }

    fun toggleAllApps() {
        call("open or close all apps") { it.toggleAllApps() }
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

    fun onNotificationClick(key: String) {
        call("take a notification click") { it.onNotificationClick(key) }
    }

    fun onNotificationClear(
        packageName: String,
        user: UserHandle,
        key: String,
        isHeadsUp: Boolean,
    ) {
        call("take a notification clear") {
            it.onNotificationClear(packageName, user, key, isHeadsUp)
        }
    }

    fun onNotificationDirectReplied(key: String) {
        call("take a notification direct reply") { it.onNotificationDirectReplied(key) }
    }

    internal fun setProvidedInsets(requestId: Int, insets: ScreenInsets) {
        call("take the provided insets") { it.setProvidedInsets(requestId, insets) }
    }

    private fun call(action: String, block: (ICarSystemUiSession) -> Unit) {
        try {
            block(session)
        } catch (e: RemoteException) {
            Log.w(TAG, "LibreAuto didn't $action", e)
        }
    }

    internal fun setLayout(geometry: CarGeometry, apps: ScreenRect) {
        presentation?.setGeometry(geometry)
        onLayoutChanged(geometry, apps)
    }

    internal fun attach(
        context: Context,
        surface: Surface,
        width: Int,
        height: Int,
        geometry: CarGeometry,
        apps: ScreenRect,
    ) {
        detach()
        onLayoutChanged(geometry, apps)
        presentation =
            CarPresentation.show(context, surface, width, height, geometry, ::onCreateView)
    }

    internal fun detach() {
        val shown = presentation ?: return
        presentation = null
        shown.close()
        onDestroyView()
    }

    internal fun dispatchTouchEvent(event: MotionEvent) {
        presentation?.dispatchTouchEvent(event)
    }

    internal fun end() {
        detach()
        onDestroy()
    }
}
