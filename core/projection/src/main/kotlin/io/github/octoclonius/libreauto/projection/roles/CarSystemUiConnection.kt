package io.github.octoclonius.libreauto.projection.roles

import android.content.Context
import android.os.IBinder
import android.util.Log
import android.view.MotionEvent
import io.github.octoclonius.libreauto.car.api.CarInfo
import io.github.octoclonius.libreauto.car.api.ICarSystemUiService
import io.github.octoclonius.libreauto.projection.call
import io.github.octoclonius.libreauto.projection.display.CarDisplays
import io.github.octoclonius.libreauto.projection.display.CarLayout
import io.github.octoclonius.libreauto.projection.display.height
import io.github.octoclonius.libreauto.projection.display.width
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.tasks.CarTasks
import java.io.Closeable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch

internal class CarSystemUiConnection(
    context: Context,
    systemUi: CarSystemUi,
    private val car: CarInfo,
    private val displays: CarDisplays,
    private val tasks: CarTasks,
    private val launcher: CarLauncherConnection,
    privileged: PrivilegedServiceConnection,
    onShowCarScreen: () -> Unit,
    private val onAppsLayout: () -> Unit,
) :
    CarComponentConnection<ICarSystemUiService>(
        context,
        "car system UI",
        systemUi,
    ),
    Closeable {

    companion object {
        private const val TAG = "CarSystemUiConnection"
    }

    private val session =
        CarSystemUiSession(
            displays,
            tasks,
            launcher,
            privileged,
            systemUi,
            onShowCarScreen,
            ::onCarDisplayFocused,
        )

    fun start(scope: CoroutineScope) {
        scope.launch { stayBound() }
        scope.launch {
            displays.systemUi.appsLayoutAnswer.filterNotNull().collect { onAppsLayout() }
        }
        scope.launch {
            whileStarted { service ->
                coroutineScope {
                    launch { requestAppsLayout(service) }
                    launch { sendDisplay(service) }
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
    }

    override fun asInterface(binder: IBinder): ICarSystemUiService =
        ICarSystemUiService.Stub.asInterface(binder)

    override fun startSession(service: ICarSystemUiService) {
        service.startSession(session, car)
    }

    override fun endSession(service: ICarSystemUiService) {
        service.endSession()
    }

    override fun onStopped() {
        displays.systemUi.setTouchableRegions(emptyList())
        displays.systemUi.clearPicture()
    }

    private fun onCarDisplayFocused(requestId: Int) {
        started.value?.call(peer, "hear that the car display has focus") {
            it.onCarDisplayFocused(requestId)
        }
    }

    private suspend fun requestAppsLayout(service: ICarSystemUiService) {
        displays.systemUi.appsLayoutRequest.filterNotNull().collect { request ->
            service.call(peer, "take the request for its apps layout") {
                it.requestAppsLayout(request.id, request.geometry)
            }
        }
    }

    private suspend fun sendDisplay(service: ICarSystemUiService) {
        displays.systemUi.state
            .distinctUntilChangedBy { it?.surface }
            .collectLatest { attached ->
                if (attached == null) {
                    service.call(peer, "detach its surface") { it.detachSurface() }
                    return@collectLatest
                }
                val layout = attached.layout
                service.call(peer, "attach its surface") {
                    it.attachSurface(
                        attached.surface,
                        layout.systemUi.width,
                        layout.systemUi.height,
                        layout.geometry,
                        layout.apps,
                    )
                }
                coroutineScope {
                    launch { sendLayout(service, layout) }
                    launch { sendTasks(service) }
                    launch { sendAllAppsOpen(service) }
                    launch { sendClusterProjection(service) }
                    launch { sendProjection(service) }
                }
            }
    }

    private suspend fun sendLayout(service: ICarSystemUiService, attached: CarLayout) {
        displays.systemUi.state
            .mapNotNull { it?.layout }
            .dropWhile { it == attached }
            .collect { layout ->
                service.call(peer, "take the layout") {
                    it.onLayoutChanged(layout.geometry, layout.apps)
                }
            }
    }

    private suspend fun sendTasks(service: ICarSystemUiService) {
        tasks.state.collect { state ->
            service.call(peer, "take the car's tasks") {
                it.onTasksChanged(state.tasks, state.isAppInFront)
            }
        }
    }

    private suspend fun sendAllAppsOpen(service: ICarSystemUiService) {
        launcher.isAllAppsOpen.collect { isOpen ->
            service.call(peer, "hear whether all apps is open") { it.onAllAppsOpenChanged(isOpen) }
        }
    }

    private suspend fun sendProjection(service: ICarSystemUiService) {
        displays.videoFocus.isProjected.collect { isProjected ->
            service.call(peer, "take the projection") { it.onProjectionChanged(isProjected) }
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
