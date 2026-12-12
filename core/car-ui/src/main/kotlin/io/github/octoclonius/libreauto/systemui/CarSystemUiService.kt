package io.github.octoclonius.libreauto.systemui

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.Surface
import io.github.octoclonius.libreauto.car.api.CAR_API_VERSION
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.CarStatusBar
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.car.api.ICarSystemUiService
import io.github.octoclonius.libreauto.car.api.ICarSystemUiSession
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.systemui.calls.CallRepository
import io.github.octoclonius.libreauto.systemui.notifications.NotificationRepository
import io.github.octoclonius.libreauto.systemui.rail.RailOrderRepository
import io.github.octoclonius.libreauto.systemui.settings.PhoneSettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow

class CarSystemUiService(
    context: Context,
    private val phoneSettings: PhoneSettingsRepository,
    private val railOrder: RailOrderRepository,
    private val notifications: NotificationRepository,
    private val calls: CallRepository,
) : ICarSystemUiService.Stub() {

    private val context = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val surface = MutableStateFlow<SystemUiSurface?>(null)
    private val screen = MutableStateFlow<SystemUiScreen?>(null)
    private val tasks = MutableStateFlow(CarTasksState.NONE)
    private var carUi: CarUi? = null

    override fun getApiVersion(): Int = CAR_API_VERSION

    override fun startSession(
        coreApiVersion: Int,
        session: ICarSystemUiSession,
        statusBar: CarStatusBar,
    ) {
        main.post {
            carUi?.close()
            notifications.startListening()
            carUi =
                CarUi(
                        context,
                        session,
                        statusBar,
                        surface,
                        screen,
                        tasks,
                        phoneSettings,
                        railOrder,
                        notifications,
                        calls,
                    )
                    .also(CarUi::start)
        }
    }

    override fun layout(geometry: CarGeometry): ScreenRect = systemUiLayout(geometry).apps

    override fun onLayout(geometry: CarGeometry, apps: ScreenRect) {
        main.post { screen.value = SystemUiScreen(geometry, apps) }
    }

    override fun attachSurface(surface: Surface, width: Int, height: Int, densityDpi: Int) {
        main.post { this.surface.value = SystemUiSurface(surface, width, height, densityDpi) }
    }

    override fun detachSurface() {
        main.post { surface.value = null }
    }

    override fun onTasks(tasks: List<CarTask>, frontTaskId: Int) {
        main.post {
            this.tasks.value = CarTasksState(tasks, frontTaskId.takeIf { it != CarTask.NO_TASK })
        }
    }

    override fun onKey(keyCode: Int) {
        main.post {
            val navigation = carUi?.navigation ?: return@post
            when (keyCode) {
                KeyEvent.KEYCODE_HOME -> navigation.onHomeButton()
                KeyEvent.KEYCODE_BACK -> navigation.onBackButton()
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent) {
        main.post { carUi?.dispatchTouchEvent(event) }
    }

    override fun endSession() {
        main.post {
            carUi?.close()
            carUi = null
            notifications.stopListening()
            surface.value = null
            screen.value = null
            tasks.value = CarTasksState.NONE
        }
    }
}
