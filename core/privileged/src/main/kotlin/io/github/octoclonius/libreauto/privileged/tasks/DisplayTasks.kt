package io.github.octoclonius.libreauto.privileged.tasks

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.ActivityTaskManager
import android.app.PendingIntent
import android.app.TaskInfo
import android.app.TaskStackListener
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.view.Display
import android.window.WindowContainerToken
import android.window.WindowContainerTransaction
import android.window.WindowOrganizer
import io.github.octoclonius.libreauto.privileged.api.DisplayTask
import io.github.octoclonius.libreauto.privileged.api.IDisplayTaskListener
import io.github.octoclonius.libreauto.privileged.api.NO_TASK
import io.github.octoclonius.libreauto.privileged.api.frontOnCar
import io.github.octoclonius.libreauto.privileged.closeAll
import io.github.octoclonius.libreauto.privileged.containedCall
import io.github.octoclonius.libreauto.privileged.display.showOnDisplay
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
        private val DISPLAY_ID = TaskInfo::class.java.getField("displayId")
        private val TOKEN = TaskInfo::class.java.getField("token")
    }

    private val taskManager = ActivityTaskManager.getInstance()
    private val taskService = ActivityTaskManager.getService()
    private val activityManager = context.getSystemService(ActivityManager::class.java)
    private val thread = HandlerThread("display-tasks").apply { start() }
    private val handler = Handler(thread.looper)
    private var reported: Report? = null
    private var pendingRestore: PendingRestore? = null
    private var pendingClusterTaskId: Int? = null
    @Volatile private var clusterId: Int? = null
    @Volatile private var clusterBlankActivity: PendingIntent? = null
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

    fun start(savedTasks: List<DisplayTask>, frontTaskId: Int) {
        if (savedTasks.isNotEmpty()) {
            handler.post { pendingRestore = PendingRestore(savedTasks, frontTaskId) }
        }
        taskManager.registerTaskStackListener(stackListener)
        handler.post(::report)
    }

    fun onClusterCreated(id: Int, blankActivity: PendingIntent) {
        clusterBlankActivity = blankActivity
        clusterId = id
        refresh()
    }

    fun onClusterReleased() {
        clusterId = null
        refresh()
    }

    @SuppressLint("MissingPermission")
    fun show(taskId: Int) {
        show(taskId, displayId)
        activityManager.moveTaskToFront(
            taskId,
            ActivityManager.MOVE_TASK_WITH_HOME,
            unanimatedLaunchOptions(context, displayId).toBundle(),
        )
    }

    fun focus() {
        taskService.focusTopTask(displayId)
        Log.i(TAG, "Focused the display $displayId")
    }

    fun showOnCluster(taskId: Int) {
        val cluster = checkNotNull(clusterId) { "There's no cluster display" }
        for (replaced in replacedOnCluster(rootTasks(), taskId)) show(replaced)
        if (topTask(cluster) == null) showBlankActivity(cluster)
        show(taskId, cluster)
    }

    private fun showBlankActivity(cluster: Int) {
        showOnDisplay(context, checkNotNull(clusterBlankActivity), cluster)
        val blank = topTask(cluster) ?: return
        containedCall(TAG, "Leaving the task ${blank.taskId} out of Recents") {
            WindowOrganizer()
                .applyTransaction(
                    WindowContainerTransaction()
                        .setTaskForceExcludedFromRecents(
                            TOKEN.get(blank) as WindowContainerToken,
                            true,
                        )
                )
        }
    }

    private fun topTask(onDisplayId: Int): TaskInfo? =
        taskManager.getTasks(1, false, false, onDisplayId).firstOrNull()

    private fun show(taskId: Int, onDisplayId: Int) {
        taskService.startActivityFromRecents(
            taskId,
            unanimatedLaunchOptions(context, onDisplayId).toBundle(),
        )
        Log.i(TAG, "Asked Android to show the task $taskId on the display $onDisplayId")
    }

    fun close(taskId: Int) {
        if (taskManager.removeTask(taskId)) {
            Log.i(TAG, "Closed the task $taskId")
        } else {
            Log.w(TAG, "The task $taskId was already gone")
        }
    }

    private fun restore(requested: List<DisplayTask>, frontTaskId: Int) {
        val packages = recentTaskPackages()
        val restorable = restorableTaskIds(requested, packages)
        pendingClusterTaskId =
            requested.firstOrNull { it.isOnCluster && it.taskId in restorable }?.taskId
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
                taskService.moveRootTaskToDisplayOnTopOrBottom(taskId, displayId, false)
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
            rootTasks().filter {
                it.packageName != homePackage &&
                    it.packageName != systemUiPackage &&
                    !it.isExcludedFromRecents
            }
        for (task in tasks) {
            taskService.moveRootTaskToDisplayOnTopOrBottom(
                task.taskId,
                Display.DEFAULT_DISPLAY,
                false,
            )
        }
        Log.i(TAG, "Moved ${tasks.size} tasks behind the phone's")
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
            .getRecentTasks(Int.MAX_VALUE, 0)
            .mapNotNull { task -> task.packageName?.let { task.taskId to it } }
            .toMap()

    private fun isInFront(tasks: List<DisplayTask>, taskId: Int): Boolean =
        tasks.frontOnCar(homePackage, systemUiPackage)?.taskId == taskId

    private fun isOnPhone(taskId: Int): Boolean =
        containedCall(TAG, "Listing the phone's tasks") {
            taskManager.getTasks(Int.MAX_VALUE, false, false, Display.DEFAULT_DISPLAY).any {
                it.taskId == taskId
            }
        } == true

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
        val clusterTaskId = pendingClusterTaskId
        if (clusterTaskId != null) {
            if (isInFront(tasks, clusterTaskId) || isOnPhone(clusterTaskId)) {
                pendingClusterTaskId = null
            } else if (clusterId != null) {
                pendingClusterTaskId = null
                containedCall(TAG, "Bringing back the task $clusterTaskId to the cluster") {
                    showOnCluster(clusterTaskId)
                }
                report()
                return
            }
        }
        taskIds = tasks.mapTo(HashSet()) { it.taskId }
        val report = Report(tasks, pendingClusterTaskId)
        if (report == reported) return
        reported = report
        listenerCall(TAG, "the tasks on the display $displayId") {
            listener.onTasks(tasks.toTypedArray(), report.pendingClusterTaskId ?: NO_TASK)
        }
    }

    private fun listTasks(): List<DisplayTask>? =
        containedCall(TAG, "Listing the tasks on the display $displayId", ::rootTasks)

    private fun rootTasks(): List<DisplayTask> {
        val cluster = clusterId
        return taskService.allRootTaskInfos
            .filter { it.isRunning }
            .mapNotNull { task ->
                val taskDisplayId = DISPLAY_ID.getInt(task)
                if (taskDisplayId != displayId && taskDisplayId != cluster) return@mapNotNull null
                task.packageName?.let {
                    DisplayTask(
                        task.taskId,
                        it,
                        isOnCluster = taskDisplayId == cluster,
                        isExcludedFromRecents = task.isExcludedFromRecents,
                    )
                }
            }
    }
}

private data class Report(val tasks: List<DisplayTask>, val pendingClusterTaskId: Int?)

private class PendingRestore(val tasks: List<DisplayTask>, val frontTaskId: Int)

private val TaskInfo.isExcludedFromRecents: Boolean
    get() = baseIntent.flags and Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS != 0

private val TaskInfo.packageName: String?
    get() = baseActivity?.packageName ?: baseIntent.component?.packageName
