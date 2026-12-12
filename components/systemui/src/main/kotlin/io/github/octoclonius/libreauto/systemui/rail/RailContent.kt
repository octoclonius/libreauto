package io.github.octoclonius.libreauto.systemui.rail

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.octoclonius.libreauto.car.api.CarStatusBar
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.systemui.CarTasksState
import io.github.octoclonius.libreauto.systemui.SystemUiLayout
import io.github.octoclonius.libreauto.systemui.calls.PhoneCall
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

@Composable
internal fun RailContent(
    layout: SystemUiLayout,
    tasks: StateFlow<CarTasksState>,
    statusBar: CarStatusBar,
    carDensities: Flow<Int>,
    state: RailState,
    actions: RailActions,
    order: StateFlow<List<CarTask>>,
    calls: StateFlow<List<PhoneCall>>,
    isCallScreenShown: StateFlow<Boolean>,
    onShownCount: (Int) -> Unit,
) {
    val context = LocalContext.current
    val apps by
        remember(context, order) {
                railApps(context, order, carDensities, RAIL_ICON_SIZE)
            }
            .collectAsStateWithLifecycle(emptyList())
    val closingTaskId by state.closingTaskId.collectAsStateWithLifecycle()
    val closedTaskIds by state.closedTaskIds.collectAsStateWithLifecycle()
    val shownTasks by tasks.collectAsStateWithLifecycle()
    val phoneCalls by calls.collectAsStateWithLifecycle()
    val callScreenShown by isCallScreenShown.collectAsStateWithLifecycle()
    val insets = layout.railContentInsets
    val padding =
        with(LocalDensity.current) {
            PaddingValues.Absolute(
                left = insets.left.toDp(),
                top = insets.top.toDp(),
                right = insets.right.toDp(),
                bottom = insets.bottom.toDp(),
            )
        }
    Rail(
        side = layout.railSide,
        isDriverOnRight = layout.isDriverOnRight,
        carStatusBar = statusBar,
        isCallUnderWay = isCallUnderWay(phoneCalls),
        contentPadding = padding,
        apps = apps.filter { it.task.taskId !in closedTaskIds },
        closingTaskId = closingTaskId,
        isAppInFront = shownTasks.frontTaskId != null || callScreenShown,
        onButtonClick = actions::onAppsButton,
        onAppClick = { actions.onAppClick(it.task) },
        onAppLongClick = { actions.onAppLongClick(it.task) },
        onAppClose = { actions.onAppClose(it.task) },
        onCancelClose = { state.cancelClosing() },
        onStatusClick = actions::onStatusClick,
        onShownCount = onShownCount,
        modifier = Modifier.fillMaxSize(),
    )
}
