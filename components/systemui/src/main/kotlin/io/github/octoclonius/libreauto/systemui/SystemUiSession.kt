package io.github.octoclonius.libreauto.systemui

import android.content.Context
import android.graphics.Rect
import android.view.View
import androidx.compose.ui.platform.ComposeView
import io.github.octoclonius.libreauto.car.component.CarGeometry
import io.github.octoclonius.libreauto.car.component.CarSystemUiSession
import io.github.octoclonius.libreauto.car.component.CarSystemUiSessionParameters
import io.github.octoclonius.libreauto.car.component.CarTask
import io.github.octoclonius.libreauto.car.designsystem.theme.CarTheme
import kotlinx.coroutines.flow.MutableStateFlow

internal class SystemUiSession(
    context: Context,
    container: SystemUiContainer,
    parameters: CarSystemUiSessionParameters,
) : CarSystemUiSession(parameters) {

    private val screen = MutableStateFlow<SystemUiScreen?>(null)
    private val tasks = MutableStateFlow(CarTasksState.NONE)
    private val isAllAppsOpen = MutableStateFlow(false)
    private val isClusterProjected = MutableStateFlow(false)
    private val carUi =
        CarUi(
            context,
            container,
            this,
            screen,
            tasks,
            isAllAppsOpen,
            isClusterProjected,
        )

    override fun onLayoutChanged(geometry: CarGeometry, apps: Rect) {
        screen.value = SystemUiScreen(geometry, apps)
    }

    override fun onCreateView(context: Context): View =
        ComposeView(context).apply { setContent { CarTheme { SystemUi(carUi) } } }

    override fun onBack(): Boolean = carUi.navigation.onBackButton()

    override fun onTasksChanged(tasks: List<CarTask>, isAppInFront: Boolean) {
        this.tasks.value = CarTasksState(tasks, isAppInFront)
    }

    override fun onAllAppsOpenChanged(isOpen: Boolean) {
        isAllAppsOpen.value = isOpen
    }

    override fun onClusterProjectionChanged(isProjected: Boolean) {
        isClusterProjected.value = isProjected
    }

    override fun onCloseSystemDialogs() {
        carUi.navigation.onCloseSystemDialogs()
    }

    override fun onShowInCallScreen() {
        carUi.navigation.onShowInCallScreen()
    }
}
