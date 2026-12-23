package io.github.octoclonius.libreauto.projection.systemui

import android.content.Context
import android.os.IBinder
import android.util.Log
import android.view.MotionEvent
import io.github.octoclonius.libreauto.car.api.CAR_API_VERSION
import io.github.octoclonius.libreauto.car.api.CarGeometry
import io.github.octoclonius.libreauto.car.api.CarStatusBar
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.car.api.ICarSystemUiService
import io.github.octoclonius.libreauto.car.api.ScreenInsets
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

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
        scope.launch {
            started.collectLatest { service ->
                if (service == null) return@collectLatest
                displays.clusterVideoFocus.isProjected.collect { isProjected ->
                    service.call(peer, "take the cluster's video focus") {
                        it.onClusterVideoFocusChanged(isProjected)
                    }
                }
            }
        }
    }

    fun getProvidedInsets(geometry: CarGeometry): ScreenInsets? =
        started.value?.call(peer, "tell its insets") { it.getProvidedInsets(geometry) }

    fun onTouchEvent(event: MotionEvent): Boolean =
        started.value?.call(peer, "take a touch") { it.onTouchEvent(event) } != null

    fun onKey(keyCode: Int) {
        val service = started.value
        if (service == null) {
            Log.w(TAG, "Dropped the key $keyCode: no car system UI session is running")
            return
        }
        service.call(peer, "take the key $keyCode") { it.onKey(keyCode) }
    }

    fun closeSystemDialogs(reason: String?) {
        started.value?.call(peer, "close its system dialogs") { it.closeSystemDialogs(reason) }
    }

    fun showInCallScreen() {
        val service = started.value
        if (service == null) {
            Log.w(TAG, "Didn't show the in-call screen: no car system UI session is running")
            return
        }
        service.call(peer, "show the in-call screen") { it.showInCallScreen() }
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
