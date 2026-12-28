package io.github.octoclonius.libreauto.projection.roles

import android.content.Context
import android.os.IBinder
import android.util.Log
import android.view.MotionEvent
import android.view.Surface
import io.github.octoclonius.libreauto.car.api.CarStatusBar
import io.github.octoclonius.libreauto.car.api.ICarSystemUiService
import io.github.octoclonius.libreauto.car.api.height
import io.github.octoclonius.libreauto.car.api.width
import io.github.octoclonius.libreauto.projection.call
import io.github.octoclonius.libreauto.projection.display.CarDisplays
import io.github.octoclonius.libreauto.projection.roles.CarSystemUiRepository.CarSystemUi
import io.github.octoclonius.libreauto.projection.tasks.CarTasks
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

internal class CarSystemUiConnection(
    context: Context,
    systemUi: CarSystemUi,
    private val session: CarSystemUiSession,
    private val displays: CarDisplays,
    private val tasks: CarTasks,
    private val statusBar: CarStatusBar,
    private val onInsetsProvided: () -> Unit,
) :
    CarComponentConnection<ICarSystemUiService>(
        context,
        "car system UI",
        systemUi,
    ) {

    companion object {
        private const val TAG = "CarSystemUiConnection"
    }

    fun start(scope: CoroutineScope) {
        scope.launch(Dispatchers.Main.immediate) { bind() }
        scope.launch {
            displays.systemUi.providedInsets.filterNotNull().collect { onInsetsProvided() }
        }
        scope.launch {
            whileStarted { service ->
                coroutineScope {
                    launch { requestInsets(service) }
                    launch { sendDisplay(service) }
                    launch { sendTasks(service) }
                    launch { sendClusterProjection(service) }
                }
            }
        }
    }

    fun onTouchEvent(event: MotionEvent): Boolean =
        started.value?.call(peer, "take a touch") { it.onTouchEvent(event) } != null

    fun onBack() {
        val service = started.value
        if (service == null) {
            Log.w(TAG, "Dropped the car's BACK: no car system UI session is running")
            return
        }
        service.call(peer, "take the car's BACK") { it.onBack() }
    }

    fun closeSystemDialogs() {
        started.value?.call(peer, "close its system dialogs") { it.closeSystemDialogs() }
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

    override fun startSession(service: ICarSystemUiService) {
        service.startSession(session, statusBar)
    }

    override fun endSession(service: ICarSystemUiService) {
        service.endSession()
    }

    override fun onStopped() {
        displays.systemUi.setTouchableRegions(emptyList())
        displays.systemUi.clearPicture()
    }

    private suspend fun requestInsets(service: ICarSystemUiService) {
        displays.systemUi.insetsRequest.filterNotNull().collect { request ->
            service.call(peer, "take the request for its insets") {
                it.requestProvidedInsets(request.id, request.geometry)
            }
        }
    }

    private suspend fun sendDisplay(service: ICarSystemUiService) {
        var attached: Surface? = null
        displays.systemUi.state.collect { state ->
            when {
                state == null -> service.call(peer, "detach its surface") { it.detachSurface() }
                state.surface == attached ->
                    service.call(peer, "take the layout") {
                        it.onLayoutChanged(state.layout.geometry, state.layout.apps)
                    }
                else ->
                    service.call(peer, "attach its surface") {
                        it.attachSurface(
                            state.surface,
                            state.layout.systemUi.width,
                            state.layout.systemUi.height,
                            state.layout.geometry,
                            state.layout.apps,
                        )
                    }
            }
            attached = state?.surface
        }
    }

    private suspend fun sendTasks(service: ICarSystemUiService) {
        tasks.state.collect { state ->
            service.call(peer, "take the car's tasks") {
                it.onTasksChanged(state.tasks, state.isAppInFront)
            }
        }
    }

    private suspend fun sendClusterProjection(service: ICarSystemUiService) {
        displays.clusterVideoFocus.isProjected.collect { isProjected ->
            service.call(peer, "take the cluster's projection") {
                it.onClusterProjectionChanged(isProjected)
            }
        }
    }
}
