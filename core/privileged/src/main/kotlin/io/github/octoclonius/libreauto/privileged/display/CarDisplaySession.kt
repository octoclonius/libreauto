package io.github.octoclonius.libreauto.privileged.display

import android.app.PendingIntent
import android.content.Context
import android.os.Parcel
import android.util.Log
import android.view.Surface
import io.github.octoclonius.libreauto.privileged.Closer
import io.github.octoclonius.libreauto.privileged.api.CarDisplayConfig
import io.github.octoclonius.libreauto.privileged.api.DisplaySize
import io.github.octoclonius.libreauto.privileged.api.ICarDisplaySession
import io.github.octoclonius.libreauto.privileged.api.IDisplayTaskListener
import io.github.octoclonius.libreauto.privileged.api.Touch
import io.github.octoclonius.libreauto.privileged.checkAppCaller
import io.github.octoclonius.libreauto.privileged.checkedCall
import io.github.octoclonius.libreauto.privileged.closingOnFailure
import io.github.octoclonius.libreauto.privileged.identityCall
import io.github.octoclonius.libreauto.privileged.input.DisplayKeys
import io.github.octoclonius.libreauto.privileged.input.keyRequestError
import io.github.octoclonius.libreauto.privileged.reportingCall
import io.github.octoclonius.libreauto.privileged.tasks.DisplayTasks
import io.github.octoclonius.libreauto.privileged.tasks.clusterTaskRequestError
import io.github.octoclonius.libreauto.privileged.tasks.showOnDisplay
import io.github.octoclonius.libreauto.privileged.tasks.taskRequestError
import java.io.Closeable

internal class CarDisplaySession
private constructor(
    private val context: Context,
    private val closer: Closer,
    private val display: VirtualCarDisplay,
    private val tasks: DisplayTasks,
    private val appUid: Int,
) : ICarDisplaySession.Stub(), Closeable {

    companion object {
        private const val TAG = "CarDisplaySession"

        fun create(
            context: Context,
            surface: Surface,
            config: CarDisplayConfig,
            listener: IDisplayTaskListener,
            appUid: Int,
        ): CarDisplaySession =
            reportingCall(TAG, "Creating the car display") {
                closingOnFailure(TAG) { closer ->
                    val display =
                        VirtualCarDisplay.create(context, surface, config.size, config.home)
                    closer.register("Releasing the car display ${display.id}", display::close)
                    val tasks = DisplayTasks(context, display.id, config, listener)
                    closer.register("Stopping watching the tasks on the car display", tasks::close)
                    tasks.start()
                    closer.register(
                        "Moving the car display's tasks to the phone",
                        tasks::moveToPhone,
                    )
                    CarDisplaySession(context, closer, display, tasks, appUid)
                }
            }
    }

    private val id: Int = display.id
    private val keys = DisplayKeys(context)
    private val lock = Any()
    private var isClosed = false

    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        checkAppCaller(TAG, code, appUid)
        return super.onTransact(code, data, reply, flags)
    }

    override fun resize(size: DisplaySize) {
        whileOpen("Resizing the car display $id") { display.resize(size) }
    }

    override fun createClusterDisplay(
        surface: Surface,
        size: DisplaySize,
        blankActivity: PendingIntent,
    ) {
        AutoCloseable(surface::release).use {
            whileOpen("Creating the cluster display") {
                tasks.onClusterCreated(display.createCluster(surface, size), blankActivity)
            }
        }
    }

    override fun resizeClusterDisplay(size: DisplaySize) {
        whileOpen("Resizing the cluster display") { display.resizeCluster(size) }
    }

    override fun releaseClusterDisplay() {
        call("Releasing the cluster display") {
            tasks.onClusterReleased()
            display.releaseCluster()
        }
    }

    override fun sendTouch(eventTimeNanos: Long, touch: Touch) {
        call("Sending a touch to the car display $id") {
            display.onTouch(eventTimeNanos, touch)
        }
    }

    override fun sendKey(keyCode: Int) {
        call("Sending the key $keyCode to the car display $id", { keyRequestError(keyCode) }) {
            keys.press(id, keyCode)
        }
    }

    override fun showActivity(activity: PendingIntent) {
        call(
            "Starting an activity on the car display $id",
            { activityRequestError(activity.isActivity) },
        ) {
            showOnDisplay(context, activity, id)
            Log.i(TAG, "Asked Android to start an activity on the display $id")
        }
    }

    override fun focus() {
        call("Focusing the car display $id") { tasks.focus() }
    }

    override fun showTask(taskId: Int) {
        call(
            "Showing the task $taskId on the car display $id",
            { taskRequestError(taskId, tasks.taskIds) },
        ) {
            tasks.show(taskId)
        }
    }

    override fun stackTask(taskId: Int) {
        call(
            "Stacking the task $taskId on the car display $id",
            { taskRequestError(taskId, tasks.taskIds) },
        ) {
            tasks.stack(taskId)
        }
    }

    override fun stackTaskOnCluster(taskId: Int) {
        call(
            "Stacking the task $taskId on the cluster",
            { clusterTaskRequestError(taskId, tasks.taskIds, tasks.hasCluster) },
        ) {
            tasks.stackOnCluster(taskId)
        }
    }

    override fun moveTaskToBack(taskId: Int) {
        call(
            "Moving the task $taskId to the back of the car display $id",
            { taskRequestError(taskId, tasks.taskIds) },
        ) {
            tasks.moveToBack(taskId)
        }
    }

    override fun closeTask(taskId: Int) {
        call(
            "Closing the task $taskId",
            { taskRequestError(taskId, tasks.taskIds) },
        ) {
            tasks.close(taskId)
        }
    }

    override fun moveTasksToPhone() {
        call("Moving the car display $id's tasks to the phone") { tasks.moveToPhone() }
    }

    override fun release() {
        close()
    }

    override fun close() {
        synchronized(lock) {
            if (isClosed) return
            isClosed = true
            identityCall(TAG, "Releasing the car display $id", closer::close)
        }
    }

    private fun whileOpen(action: String, block: () -> Unit) {
        synchronized(lock) {
            check(!isClosed) { "$action refused: the car display $id is released" }
            reportingCall(TAG, action, block)
        }
    }

    private fun call(action: String, refusal: () -> String? = { null }, block: () -> Unit) {
        synchronized(lock) {
            if (isClosed) {
                Log.w(TAG, "$action refused: the car display is released")
                return
            }
            checkedCall(TAG, action, refusal(), block)
        }
    }
}
