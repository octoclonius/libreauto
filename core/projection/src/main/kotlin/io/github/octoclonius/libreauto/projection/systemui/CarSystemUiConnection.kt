package io.github.octoclonius.libreauto.projection.systemui

import android.content.Context
import android.os.IBinder
import android.util.Log
import android.view.KeyEvent
import android.view.MotionEvent
import io.github.octoclonius.libreauto.car.api.CAR_API_VERSION
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.CarStatusBar
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.car.api.ICarSystemUiService
import io.github.octoclonius.libreauto.car.api.ScreenRect
import io.github.octoclonius.libreauto.projection.call
import io.github.octoclonius.libreauto.projection.display.CarDisplays
import io.github.octoclonius.libreauto.projection.roles.CarComponentConnection
import io.github.octoclonius.libreauto.projection.roles.CarSystemUiRepository.CarSystemUi
import io.github.octoclonius.libreauto.projection.tasks.CarTasks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal class CarSystemUiConnection(
    context: Context,
    systemUi: CarSystemUi,
    private val session: CarSystemUiSession,
    private val displays: CarDisplays,
    private val tasks: CarTasks,
    private val statusBar: CarStatusBar,
    private val onStarted: () -> Unit,
) :
    CarComponentConnection<ICarSystemUiService>(
        context,
        "car system UI",
        systemUi.service,
        systemUi.signer,
    ) {

    private companion object {
        const val TAG = "CarSystemUiConnection"
        const val START_TIMEOUT_MILLIS = 2_000L
    }

    fun start(scope: CoroutineScope) {
        scope.launch(Dispatchers.Main.immediate) { bind() }
        scope.launch {
            started.collectLatest { service ->
                if (service == null) return@collectLatest
                displays.systemUi.state
                    .distinctUntilChangedBy { it?.surface }
                    .collect { state ->
                        if (state == null) {
                            service.call(peer, "detach its surface") { it.detachSurface() }
                        } else {
                            service.call(peer, "attach its surface") {
                                it.attachSurface(
                                    state.surface,
                                    state.width,
                                    state.height,
                                    state.densityDpi,
                                )
                            }
                        }
                    }
            }
        }
        scope.launch {
            started.collectLatest { service ->
                if (service == null) return@collectLatest
                onStarted()
                displays.systemUi.state
                    .filterNotNull()
                    .map { it.geometry to it.apps }
                    .distinctUntilChanged()
                    .collect { (geometry, apps) ->
                        service.call(peer, "take the layout") { it.onLayoutChanged(geometry, apps) }
                    }
            }
        }
        scope.launch {
            started.collectLatest { service ->
                if (service == null) return@collectLatest
                tasks.state.collect { state ->
                    service.call(peer, "take the car's tasks") {
                        it.onTasksChanged(state.tasks, state.frontTaskId ?: CarTask.NO_TASK)
                    }
                }
            }
        }
    }

    suspend fun awaitStarted() {
        val isStarted = withTimeoutOrNull(START_TIMEOUT_MILLIS) { started.first { it != null } }
        if (isStarted == null) {
            Log.w(TAG, "The car system UI didn't start within $START_TIMEOUT_MILLIS ms")
        }
    }

    fun getAppsArea(geometry: CarGeometry): ScreenRect? =
        started.value?.call(peer, "tell the apps area") { it.getAppsArea(geometry) }

    fun onTouchEvent(event: MotionEvent): Boolean =
        started.value?.call(peer, "take a touch") { it.onTouchEvent(event) } != null

    fun onKey(keyCode: Int) {
        val isForwarded =
            started.value?.call(peer, "take the key $keyCode") { it.onKey(keyCode) } != null
        if (isForwarded) return
        when (keyCode) {
            KeyEvent.KEYCODE_HOME -> displays.car.showHome()
            KeyEvent.KEYCODE_BACK -> displays.car.sendKey(KeyEvent.KEYCODE_BACK)
        }
    }

    override fun close() {
        session.close()
        super.close()
    }

    override fun asInterface(binder: IBinder): ICarSystemUiService =
        ICarSystemUiService.Stub.asInterface(binder)

    override fun apiVersion(service: ICarSystemUiService): Int = service.apiVersion

    override fun startSession(service: ICarSystemUiService) {
        service.startSession(CAR_API_VERSION, session, statusBar)
    }

    override fun endSession(service: ICarSystemUiService) {
        service.endSession()
    }

    override fun onStopped() {
        displays.systemUi.setTouchableRegions(emptyList())
        displays.systemUi.clearPicture()
    }
}
