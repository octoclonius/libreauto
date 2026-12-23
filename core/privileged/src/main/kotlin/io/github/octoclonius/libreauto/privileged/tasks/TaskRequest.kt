package io.github.octoclonius.libreauto.privileged.tasks

import io.github.octoclonius.libreauto.privileged.api.DisplayTask
import io.github.octoclonius.libreauto.privileged.api.NO_TASK

internal fun taskRequestError(taskId: Int, carTaskIds: Set<Int>): String? =
    if (taskId !in carTaskIds) "The task $taskId isn't on the car display" else null

internal fun restoreRequestError(taskIds: List<Int>, frontTaskId: Int): String? =
    when {
        taskIds.toSet().size != taskIds.size -> "The tasks $taskIds repeat"
        frontTaskId != NO_TASK && frontTaskId !in taskIds ->
            "The front task $frontTaskId isn't one of the tasks $taskIds"
        else -> null
    }

internal fun restorableTaskIds(requested: List<DisplayTask>, packages: Map<Int, String>): Set<Int> =
    requested.filter { packages[it.taskId] == it.packageName }.mapTo(LinkedHashSet()) { it.taskId }

internal fun replacedOnCluster(tasks: List<DisplayTask>, taskId: Int): List<Int> =
    tasks.filter { it.isOnCluster && it.taskId != taskId }.map { it.taskId }.asReversed()
