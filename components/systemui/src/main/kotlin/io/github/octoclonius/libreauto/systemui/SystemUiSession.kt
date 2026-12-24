package io.github.octoclonius.libreauto.systemui

import android.content.Context
import android.view.View
import androidx.compose.ui.platform.ComposeView
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.car.component.CarSystemUiSession
import io.github.octoclonius.libreauto.car.component.CarSystemUiSessionParameters
import io.github.octoclonius.libreauto.car.designsystem.theme.CarTheme
import kotlinx.coroutines.flow.MutableStateFlow

internal class SystemUiSession(
    context: Context,
    private val container: SystemUiContainer,
    parameters: CarSystemUiSessionParameters,
) : CarSystemUiSession(parameters) {

    private val isOnScreen = MutableStateFlow(false)
    private val screen = MutableStateFlow<SystemUiScreen?>(null)
    private val tasks = MutableStateFlow(CarTasksState.NONE)
    private val isClusterProjected = MutableStateFlow(false)
    private val carUi =
        CarUi(
            context,
            this,
            isOnScreen,
            screen,
            tasks,
            isClusterProjected,
            container.phoneSettingsRepository,
            container.railOrderRepository,
            container.notificationRepository,
            container.callRepository,
        )

    init {
        container.notificationRepository.startListening()
    }

    override fun onLayoutChanged(geometry: CarGeometry, apps: ScreenRect) {
        screen.value = SystemUiScreen(geometry, apps)
    }

    override fun onCreateView(context: Context): View {
        isOnScreen.value = true
        return ComposeView(context).apply { setContent { CarTheme { carUi.Content() } } }
    }

    override fun onDestroyView() {
        isOnScreen.value = false
    }

    override fun onBack() {
        carUi.navigation.onBackButton()
    }

    override fun onTasksChanged(tasks: List<CarTask>, isAppInFront: Boolean) {
        this.tasks.value = CarTasksState(tasks, isAppInFront)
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

    override fun onDestroy() {
        carUi.close()
        container.notificationRepository.stopListening()
    }
}
