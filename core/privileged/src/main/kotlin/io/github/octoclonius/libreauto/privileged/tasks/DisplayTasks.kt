package io.github.octoclonius.libreauto.privileged.tasks

import android.app.ActivityManager
import android.app.ActivityTaskManager
import android.app.PendingIntent
import android.app.TaskInfo
import android.app.TaskStackListener
import android.app.WindowConfiguration
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.HandlerThread
import android.util.Log
import android.view.Display
import android.window.WindowContainerTransaction
import android.window.WindowOrganizer
import io.github.octoclonius.libreauto.privileged.api.CarDisplayConfig
import io.github.octoclonius.libreauto.privileged.api.DisplayTask
import io.github.octoclonius.libreauto.privileged.api.IDisplayTaskListener
import io.github.octoclonius.libreauto.privileged.api.NO_TASK
import io.github.octoclonius.libreauto.privileged.api.apps
import io.github.octoclonius.libreauto.privileged.api.frontOnCar
import io.github.octoclonius.libreauto.privileged.containedCall
import io.github.octoclonius.libreauto.privileged.listenerCall
import io.github.octoclonius.libreauto.teardown.closeAll
import java.io.Closeable

internal class DisplayTasks(
    private val context: Context,
    private val displayId: Int,
    private val config: CarDisplayConfig,
    private val listener: IDisplayTaskListener,
) : Closeable {

    companion object {
        private const val TAG = "DisplayTasks"
    }

    private val homePackage = config.home.packageName
    private val systemUiPackage = config.systemUiPackage
    private val taskManager = ActivityTaskManager.getInstance()
    private val taskService = ActivityTaskManager.getService()
    private val activityManager = context.getSystemService(ActivityManager::class.java)
    private val thread = HandlerThread("display-tasks").apply { start() }
    private val handler = Handler(thread.looper)
    private var reported: Report? = null
    private var isRestorePending = config.savedTasks.isNotEmpty()
    private var pendingClusterTaskId: Int? = null
    @Volatile private var cluster: Cluster? = null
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

    val hasCluster: Boolean
        get() = cluster != null

    fun start() {
        taskManager.registerTaskStackListener(stackListener)
        handler.post(::report)
    }

    fun onClusterCreated(id: Int, blankActivity: PendingIntent) {
        cluster = Cluster(id, blankActivity)
        refresh()
    }

    fun onClusterReleased() {
        cluster = null
        refresh()
    }

    fun show(taskId: Int) {
        show(taskId, displayId)
        activityManager.moveTaskToFront(
            taskId,
            ActivityManager.MOVE_TASK_WITH_HOME,
            unanimatedLaunchOptions(context, displayId).toBundle(),
        )
    }

    fun stack(taskId: Int) {
        val running = taskService.allRootTaskInfos.filter { it.isRunning }
        show(taskId, displayId)
        val stacked = running.firstOrNull { it.taskId == taskId } ?: return
        if (!stacked.bringsHome) return
        val covered =
            running
                .filter { it.displayId == displayId && it.taskId != taskId }
                .takeWhile { it.packageName != homePackage }
        val transaction = WindowContainerTransaction()
        for (task in covered.asReversed() + stacked) transaction.reorder(task.token, true)
        WindowOrganizer().applyTransaction(transaction)
    }

    fun focus() {
        taskService.focusTopTask(displayId)
        Log.i(TAG, "Focused the display $displayId")
    }

    fun stackOnCluster(taskId: Int) {
        val cluster = checkNotNull(cluster) { "There's no cluster display" }
        if (topTask(cluster.displayId) == null) showBlankActivity(cluster)
        show(taskId, cluster.displayId)
    }

    private fun showBlankActivity(cluster: Cluster) {
        showOnDisplay(context, cluster.blankActivity, cluster.displayId)
        val blank = topTask(cluster.displayId) ?: return
        containedCall(TAG, "Leaving the task ${blank.taskId} out of Recents") {
            WindowOrganizer()
                .applyTransaction(
                    WindowContainerTransaction().setTaskForceExcludedFromRecents(blank.token, true)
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

    fun moveToBack(taskId: Int) {
        val task = taskService.allRootTaskInfos.firstOrNull { it.taskId == taskId }
        if (task == null) {
            Log.w(TAG, "The task $taskId was already gone")
        } else if (task.displayId == displayId) {
            WindowOrganizer()
                .applyTransaction(WindowContainerTransaction().reorder(task.token, false))
        } else {
            taskService.moveRootTaskToDisplayOnTopOrBottom(taskId, displayId, false)
        }
    }

    fun close(taskId: Int) {
        if (taskManager.removeTask(taskId)) {
            Log.i(TAG, "Closed the task $taskId")
        } else {
            Log.w(TAG, "The task $taskId was already gone")
        }
    }

    private fun restore(requested: List<DisplayTask>, frontTaskId: Int?) {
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
        for (taskId in restorable) {
            if (taskId == frontTaskId) continue
            try {
                taskService.moveRootTaskToDisplayOnTopOrBottom(taskId, displayId, false)
                Log.i(TAG, "Brought back the task $taskId behind the home")
            } catch (e: IllegalArgumentException) {
                Log.i(TAG, "Didn't bring back the task $taskId: ${e.message}")
            }
        }
        if (frontTaskId == null || frontTaskId !in restorable) return
        try {
            show(frontTaskId)
        } catch (e: IllegalArgumentException) {
            Log.i(TAG, "Didn't bring back the front task $frontTaskId: ${e.message}")
        }
    }

    fun moveToPhone() {
        for (task in rootTasks().apps(homePackage, systemUiPackage)) {
            taskService.moveRootTaskToDisplayOnTopOrBottom(
                task.taskId,
                Display.DEFAULT_DISPLAY,
                false,
            )
            Log.i(TAG, "Moved the task ${task.taskId} behind the phone's")
        }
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
        if (isRestorePending) {
            if (tasks.none { it.packageName == homePackage }) return
            isRestorePending = false
            containedCall(TAG, "Bringing back the tasks to the display $displayId") {
                restore(config.savedTasks, config.frontTaskId)
            }
            report()
            return
        }
        val clusterTaskId = pendingClusterTaskId
        if (clusterTaskId != null) {
            if (isInFront(tasks, clusterTaskId) || isOnPhone(clusterTaskId)) {
                pendingClusterTaskId = null
            } else if (hasCluster) {
                pendingClusterTaskId = null
                containedCall(TAG, "Bringing back the task $clusterTaskId to the cluster") {
                    stackOnCluster(clusterTaskId)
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
        val clusterId = cluster?.displayId
        return taskService.allRootTaskInfos
            .filter { it.isRunning }
            .mapNotNull { task ->
                val taskDisplayId = task.displayId
                if (taskDisplayId != displayId && taskDisplayId != clusterId) return@mapNotNull null
                task.packageName?.let {
                    DisplayTask(
                        task.taskId,
                        it,
                        isOnCluster = taskDisplayId == clusterId,
                        isExcludedFromRecents = task.isExcludedFromRecents,
                        uid = task.effectiveUid,
                    )
                }
            }
    }
}

private data class Report(val tasks: List<DisplayTask>, val pendingClusterTaskId: Int?)

private class Cluster(val displayId: Int, val blankActivity: PendingIntent)

private val TaskInfo.isExcludedFromRecents: Boolean
    get() =
        topActivityType == WindowConfiguration.ACTIVITY_TYPE_HOME ||
            baseIntent.flags and Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS != 0

private val TaskInfo.bringsHome: Boolean
    get() = baseIntent.flags and Intent.FLAG_ACTIVITY_TASK_ON_HOME != 0

private val TaskInfo.packageName: String?
    get() = baseActivity?.packageName ?: baseIntent.component?.packageName
