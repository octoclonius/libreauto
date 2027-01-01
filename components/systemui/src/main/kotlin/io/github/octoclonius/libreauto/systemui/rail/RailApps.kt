package io.github.octoclonius.libreauto.systemui.rail

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.UserHandle
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.car.designsystem.icon.CarIcon
import io.github.octoclonius.libreauto.car.designsystem.icon.badgedCarIcon
import io.github.octoclonius.libreauto.car.designsystem.icon.defaultCarIcon
import io.github.octoclonius.libreauto.systemui.CarTasksState
import io.github.octoclonius.libreauto.triggers.configurationTriggers
import io.github.octoclonius.libreauto.triggers.packageTriggers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn

internal const val MAX_RAIL_APPS = 4

internal data class RailApp(val task: CarTask, val label: String, val icon: CarIcon)

private data class AppKey(
    val packageName: String,
    val user: UserHandle,
    val activity: String?,
    val sourceDir: String?,
)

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
): Flow<List<RailApp>> {
    val icons = HashMap<AppKey, CarIcon>()
    return combine(
            order,
            carDensities,
            packageTriggers(context),
            configurationTriggers(context),
        ) { tasks, carDensity, _, _ ->
            tasks.take(MAX_RAIL_APPS).map { task ->
                railApp(context, task, icons).also { it.icon.load(carDensity, RAIL_ICON_SIZES) }
            }
        }
        .flowOn(Dispatchers.IO)
}

private fun railApp(
    context: Context,
    task: CarTask,
    icons: MutableMap<AppKey, CarIcon>,
): RailApp {
    val packageManager = context.packageManager
    val launcherApps = context.getSystemService(LauncherApps::class.java)
    val packageName = task.packageName
    val user = UserHandle.getUserHandleForUid(task.uid)
    val launcher = launcherApps.getActivityList(packageName, user).firstOrNull()?.activityInfo
    val app =
        launcher?.applicationInfo
            ?: try {
                packageManager.getApplicationInfo(packageName, 0)
            } catch (_: PackageManager.NameNotFoundException) {
                null
            }
    val label = (launcher ?: app)?.loadLabel(packageManager) ?: packageName
    val icon =
        icons.getOrPut(AppKey(packageName, user, launcher?.name, app?.sourceDir)) {
            if (app == null) defaultCarIcon(context)
            else badgedCarIcon(context, app, user, launcher?.iconResource ?: app.icon)
        }
    return RailApp(task, packageManager.getUserBadgedLabel(label, user).toString(), icon)
}
