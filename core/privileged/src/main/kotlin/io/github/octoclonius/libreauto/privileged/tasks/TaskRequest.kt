package io.github.octoclonius.libreauto.privileged.tasks

import io.github.octoclonius.libreauto.privileged.api.DisplayTask

internal fun taskRequestError(taskId: Int, carTaskIds: Set<Int>): String? =
    if (taskId !in carTaskIds) "The task $taskId isn't on the car display" else null

internal fun clusterTaskRequestError(
    taskId: Int,
    carTaskIds: Set<Int>,
    hasClusterDisplay: Boolean,
): String? =
    if (!hasClusterDisplay) "There's no cluster display" else taskRequestError(taskId, carTaskIds)

internal fun restorableTaskIds(requested: List<DisplayTask>, packages: Map<Int, String>): Set<Int> =
    requested.filter { packages[it.taskId] == it.packageName }.mapTo(LinkedHashSet()) { it.taskId }

internal fun replacedOnCluster(tasks: List<DisplayTask>, taskId: Int): List<Int> =
    tasks
        .filter { it.isOnCluster && !it.isExcludedFromRecents && it.taskId != taskId }
        .map { it.taskId }
        .asReversed()
