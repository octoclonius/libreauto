package io.github.octoclonius.libreauto.projection.systemui

import android.app.PendingIntent
import android.util.Log
import android.view.KeyEvent
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.car.api.ICarSystemUiSession
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.projection.display.CarDisplays
import io.github.octoclonius.libreauto.projection.tasks.CarTasks

internal class CarSystemUiSession(
    private val displays: CarDisplays,
    private val tasks: CarTasks,
) : ICarSystemUiSession.Stub() {

    private companion object {
        const val TAG = "CarSystemUiSession"
    }

    override fun setTouchableRegions(regions: List<ScreenRect?>) {
        displays.systemUi.setTouchableRegions(regions.filterNotNull())
    }

    override fun showHome() {
        displays.car.showHome()
    }

    override fun showAllApps() {
        displays.car.showAllApps()
    }

    override fun sendBack() {
        displays.car.sendKey(KeyEvent.KEYCODE_BACK)
    }

    override fun showTask(taskId: Int) {
        carTask(taskId)?.let(tasks::show)
    }

    override fun closeTask(taskId: Int) {
        carTask(taskId)?.let(tasks::close)
    }

    override fun showActivity(activity: PendingIntent) {
        displays.car.showActivity(activity)
    }

    private fun carTask(taskId: Int): CarTask? {
        val task = tasks.state.value.tasks.firstOrNull { it.taskId == taskId }
        if (task == null) Log.w(TAG, "Refused the task $taskId: it isn't on the car display")
        return task
    }
}
