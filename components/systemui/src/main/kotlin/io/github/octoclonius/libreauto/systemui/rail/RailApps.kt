package io.github.octoclonius.libreauto.systemui.rail

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import androidx.compose.ui.unit.Dp
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.car.designsystem.icon.loadCarIcon
import io.github.octoclonius.libreauto.systemui.CarTasksState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

internal const val MAX_RAIL_APPS = 4

internal class RailApp(val task: CarTask, val label: String, val icon: Drawable)

private class AppLook(val label: String, val icon: Drawable)

internal fun withoutClosed(state: CarTasksState, closed: Set<Int>): CarTasksState =
    if (closed.isEmpty()) state else state.copy(tasks = state.tasks.filter { it.taskId !in closed })

internal fun railOrder(taskIds: List<Int>, state: CarTasksState, shown: Int): List<CarTask> {
    val stillOpen = taskIds.mapNotNull { id -> state.tasks.find { it.taskId == id } }
    val opened = state.tasks.filter { it !in stillOpen }
    val next = opened + stillOpen
    val front = next.indexOfFirst { it.taskId == state.frontTaskId }
    return if (front < shown) next
    else listOf(next[front]) + next.filterIndexed { i, _ -> i != front }
}

internal fun railApps(
    context: Context,
    order: Flow<List<CarTask>>,
    carDensities: Flow<Int>,
    size: Dp,
): Flow<List<RailApp>> = flow {
    val looks = HashMap<Pair<String, Int>, AppLook>()
    combine(order, carDensities, ::Pair).collect { (tasks, carDensity) ->
        emit(
            tasks.map { task ->
                val look =
                    looks.getOrPut(task.packageName to carDensity) {
                        appLook(context, task.packageName, carDensity, size)
                    }
                RailApp(task, look.label, look.icon)
            }
        )
    }
}
    .flowOn(Dispatchers.IO)

private fun appLook(
    context: Context,
    packageName: String,
    carDensity: Int,
    size: Dp,
): AppLook {
    val packageManager = context.packageManager
    val launcher =
        packageManager
            .queryIntentActivities(
                Intent(Intent.ACTION_MAIN)
                    .addCategory(Intent.CATEGORY_LAUNCHER)
                    .setPackage(packageName),
                0,
            )
            .firstOrNull()
    if (launcher != null) {
        return AppLook(
            launcher.loadLabel(packageManager).toString(),
            launcher.loadCarIcon(packageManager, carDensity, size),
        )
    }
    return try {
        val info =
            packageManager.getApplicationInfo(
                packageName,
                0,
            )
        AppLook(
            info.loadLabel(packageManager).toString(),
            info.loadCarIcon(packageManager, carDensity, size),
        )
    } catch (e: PackageManager.NameNotFoundException) {
        AppLook(packageName, packageManager.defaultActivityIcon)
    }
}
