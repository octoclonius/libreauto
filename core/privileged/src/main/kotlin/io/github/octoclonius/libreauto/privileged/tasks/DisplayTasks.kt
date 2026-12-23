package io.github.octoclonius.libreauto.privileged.tasks

import android.app.ActivityManager
import android.app.TaskInfo
import android.app.TaskStackListener
import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.view.Display
import io.github.octoclonius.libreauto.privileged.SystemServices
import io.github.octoclonius.libreauto.privileged.api.DisplayTask
import io.github.octoclonius.libreauto.privileged.api.IDisplayTaskListener
import io.github.octoclonius.libreauto.privileged.closeAll
import io.github.octoclonius.libreauto.privileged.containedCall
import io.github.octoclonius.libreauto.privileged.display.unanimatedLaunchOptions
import io.github.octoclonius.libreauto.privileged.listenerCall
import java.io.Closeable

internal class DisplayTasks(
    private val context: Context,
    private val displayId: Int,
    private val homePackage: String,
    private val systemUiPackage: String,
    private val listener: IDisplayTaskListener,
) : Closeable {

    companion object {
        private const val TAG = "DisplayTasks"
    }

    private val taskManager = SystemServices.activityTaskManager()
    private val activityManager = context.getSystemService(ActivityManager::class.java)
    private val thread = HandlerThread("display-tasks").apply { start() }
    private val handler = Handler(thread.looper)
    private var reported: List<DisplayTask>? = null
    private var pendingRestore: PendingRestore? = null
    @Volatile private var isClosed = false

    @Volatile
    var taskIds: Set<Int> = emptySet()
        private set

    private val stackListener =
        object : TaskStackListener() {
            override fun onTaskStackChanged() {
                refresh()
            }

            override fun onTaskCreated(taskId: Int, componentName: ComponentName?) {
                refresh()
            }

            override fun onTaskRemoved(taskId: Int) {
                refresh()
            }

            override fun onTaskMovedToFront(taskInfo: ActivityManager.RunningTaskInfo) {
                refresh()
            }

            override fun onTaskMovedToBack(taskInfo: ActivityManager.RunningTaskInfo) {
                refresh()
            }

            override fun onTaskDisplayChanged(taskId: Int, newDisplayId: Int) {
                refresh()
            }
        }

    fun start(openTasks: List<DisplayTask>, frontTaskId: Int) {
        if (openTasks.isNotEmpty()) {
            handler.post { pendingRestore = PendingRestore(openTasks, frontTaskId) }
        }
        taskManager.registerTaskStackListener(stackListener)
        handler.post(::report)
    }

    fun show(taskId: Int) {
        val options = unanimatedLaunchOptions(context, displayId).toBundle()
        taskManager.startActivityFromRecents(taskId, options)
        taskManager.moveTaskToFront(
            null,
            context.packageName,
            taskId,
            ActivityManager.MOVE_TASK_WITH_HOME,
            options,
        )
        Log.i(TAG, "Showed the task $taskId on the display $displayId")
    }

    fun close(taskId: Int) {
        if (taskManager.removeTask(taskId)) {
            Log.i(TAG, "Closed the task $taskId on the display $displayId")
        } else {
            Log.w(TAG, "The task $taskId on the display $displayId was already gone")
        }
    }

    private fun restore(requested: List<DisplayTask>, frontTaskId: Int) {
        val packages = recentTaskPackages()
        val restorable = restorableTaskIds(requested, packages)
        for (task in requested) {
            if (task.taskId in restorable) continue
            val reason =
                packages[task.taskId]?.let { "it's now $it's, not ${task.packageName}'s" }
                    ?: "it's gone"
            Log.i(TAG, "Didn't bring back the task ${task.taskId}: $reason")
        }
        var moved = 0
        for (taskId in restorable) {
            if (taskId == frontTaskId) continue
            try {
                taskManager.moveRootTaskToDisplayOnTopOrBottom(taskId, displayId, false)
                moved++
            } catch (e: IllegalArgumentException) {
                Log.i(TAG, "Didn't bring back the task $taskId: ${e.message}")
            }
        }
        Log.i(TAG, "Brought back $moved tasks behind the home on the display $displayId")
        if (frontTaskId !in restorable) return
        try {
            show(frontTaskId)
        } catch (e: IllegalArgumentException) {
            Log.i(TAG, "Didn't bring back the front task $frontTaskId: ${e.message}")
        }
    }

    fun moveToPhone() {
        val tasks =
            taskManager.getTasks(Int.MAX_VALUE, false, false, displayId).filter {
                it.packageName != homePackage && it.packageName != systemUiPackage
            }
        for (task in tasks) {
            taskManager.moveRootTaskToDisplayOnTopOrBottom(
                task.taskId,
                Display.DEFAULT_DISPLAY,
                false,
            )
        }
        Log.i(TAG, "Moved ${tasks.size} tasks from the display $displayId behind the phone's")
    }

    override fun close() {
        isClosed = true
        closeAll(TAG) {
            step("Unregistering the task stack listener") {
                taskManager.unregisterTaskStackListener(stackListener)
            }
            step("Stopping the task thread") {
                thread.quitSafely()
                thread.join()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun recentTaskPackages(): Map<Int, String> =
        activityManager
            .getRecentTasks(Int.MAX_VALUE, ActivityManager.RECENT_WITH_EXCLUDED)
            .mapNotNull { task -> task.packageName?.let { task.taskId to it } }
            .toMap()

    private fun refresh() {
        if (!isClosed) handler.post(::report)
    }

    private fun report() {
        val tasks = listTasks() ?: return
        val restoring = pendingRestore
        if (restoring != null) {
            if (tasks.none { it.packageName == homePackage }) return
            pendingRestore = null
            containedCall(TAG, "Bringing back the tasks to the display $displayId") {
                restore(restoring.tasks, restoring.frontTaskId)
            }
            report()
            return
        }
        taskIds = tasks.mapTo(HashSet()) { it.taskId }
        if (tasks == reported) return
        reported = tasks
        listenerCall(TAG, "the tasks on the display $displayId") {
            listener.onTasks(tasks.toTypedArray())
        }
    }

    private fun listTasks(): List<DisplayTask>? =
        containedCall(TAG, "Listing the tasks on the display $displayId") {
            taskManager
                .getAllRootTaskInfosOnDisplay(displayId)
                .filter { it.isRunning }
                .mapNotNull { task -> task.packageName?.let { DisplayTask(task.taskId, it) } }
        }
}

private class PendingRestore(val tasks: List<DisplayTask>, val frontTaskId: Int)

private val TaskInfo.packageName: String?
    get() = baseActivity?.packageName ?: baseIntent.component?.packageName
