package io.github.octoclonius.libreauto.systemui

import android.content.Context
import android.view.KeyEvent
import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.CarStatusBar
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.car.api.ScreenInsets
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.car.component.CarSystemUiService
import io.github.octoclonius.libreauto.car.component.CarSystemUiSession
import io.github.octoclonius.libreauto.car.designsystem.theme.CarTheme
import kotlinx.coroutines.flow.MutableStateFlow

class SystemUiService : CarSystemUiService() {

    private val isOnScreen = MutableStateFlow(false)
    private val screen = MutableStateFlow<SystemUiScreen?>(null)
    private val tasks = MutableStateFlow(CarTasksState.NONE)
    private val isClusterProjected = MutableStateFlow(false)
    private val carUi = MutableStateFlow<CarUi?>(null)

    override fun getProvidedInsets(geometry: CarGeometry): ScreenInsets =
        systemUiLayout(geometry).providedInsets

    override fun onSessionStarted(
        coreApiVersion: Int,
        session: CarSystemUiSession,
        statusBar: CarStatusBar,
    ) {
        val container = systemUiContainer
        container.notificationRepository.startListening()
        carUi.value =
            CarUi(
                    applicationContext,
                    session,
                    statusBar,
                    isOnScreen,
                    screen,
                    tasks,
                    isClusterProjected,
                    container.phoneSettingsRepository,
                    container.railOrderRepository,
                    container.notificationRepository,
                    container.callRepository,
                )
                .also(CarUi::start)
    }

    override fun onLayoutChanged(geometry: CarGeometry, apps: ScreenRect) {
        screen.value = SystemUiScreen(geometry, apps)
    }

    override fun onCreateView(context: Context): View {
        isOnScreen.value = true
        return ComposeView(context).apply {
            setContent {
                val shown by carUi.collectAsStateWithLifecycle()
                CarTheme { shown?.Content() }
            }
        }
    }

    override fun onDestroyView() {
        isOnScreen.value = false
    }

    override fun onTasksChanged(tasks: List<CarTask>, frontTaskId: Int) {
        this.tasks.value = CarTasksState(tasks, frontTaskId.takeIf { it != CarTask.NO_TASK })
    }

    override fun onKey(keyCode: Int) {
        val navigation = carUi.value?.navigation ?: return
        if (keyCode == KeyEvent.KEYCODE_BACK) navigation.onBackButton()
    }

    override fun onCloseSystemDialogs(reason: String?) {
        carUi.value?.navigation?.onCloseSystemDialogs()
    }

    override fun onShowInCallScreen() {
        carUi.value?.navigation?.onShowInCallScreen()
    }

    override fun onClusterVideoFocusChanged(isProjected: Boolean) {
        isClusterProjected.value = isProjected
    }

    override fun onSessionEnded() {
        val ended = carUi.value ?: return
        carUi.value = null
        ended.close()
        systemUiContainer.notificationRepository.stopListening()
        screen.value = null
        tasks.value = CarTasksState.NONE
        isClusterProjected.value = false
    }
}
