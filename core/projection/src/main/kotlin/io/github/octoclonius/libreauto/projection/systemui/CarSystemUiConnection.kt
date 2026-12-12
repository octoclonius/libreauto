package io.github.octoclonius.libreauto.projection.systemui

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
import io.github.octoclonius.libreauto.projection.tasks.CarTasks
import java.io.Closeable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

internal class CarSystemUiConnection(
    private val service: ICarSystemUiService?,
    private val session: CarSystemUiSession,
    private val displays: CarDisplays,
    private val tasks: CarTasks,
    private val statusBar: CarStatusBar,
) : Closeable {

    private companion object {
        const val TAG = "CarSystemUiConnection"
        const val PEER = "The car system UI"
    }

    @Volatile private var started: ICarSystemUiService? = null

    fun start(scope: CoroutineScope) {
        val connected = service
        if (connected == null) {
            Log.w(TAG, "No car system UI: HOME and BACK act on their own")
            return
        }
        val apiVersion = connected.call(PEER, "tell its API version") { it.apiVersion } ?: return
        connected.call(PEER, "start its session") {
            it.startSession(CAR_API_VERSION, session, statusBar)
        } ?: return
        Log.i(TAG, "Started the car system UI's session, API $apiVersion")
        started = connected
        scope.launch {
            displays.systemUi.state
                .distinctUntilChangedBy { it?.surface }
                .collect { state ->
                    if (state == null) {
                        connected.call(PEER, "detach its surface") { it.detachSurface() }
                    } else {
                        connected.call(PEER, "attach its surface") {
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
        scope.launch {
            displays.systemUi.state
                .filterNotNull()
                .map { it.geometry to it.apps }
                .distinctUntilChanged()
                .collect { (geometry, apps) ->
                    connected.call(PEER, "take the layout") { it.onLayout(geometry, apps) }
                }
        }
        scope.launch {
            tasks.state.collect { state ->
                connected.call(PEER, "take the car's tasks") {
                    it.onTasks(state.tasks, state.frontTaskId ?: CarTask.NO_TASK)
                }
            }
        }
    }

    fun layout(geometry: CarGeometry): ScreenRect? =
        started?.call(PEER, "lay out the screen") { it.layout(geometry) }

    fun onTouchEvent(event: MotionEvent): Boolean =
        started?.call(PEER, "take a touch") { it.onTouchEvent(event) } != null

    fun onKey(keyCode: Int) {
        val isForwarded = started?.call(PEER, "take the key $keyCode") { it.onKey(keyCode) } != null
        if (isForwarded) return
        when (keyCode) {
            KeyEvent.KEYCODE_HOME -> displays.car.showHome()
            KeyEvent.KEYCODE_BACK -> displays.car.sendKey(KeyEvent.KEYCODE_BACK)
        }
    }

    override fun close() {
        started?.call(PEER, "end its session") { it.endSession() }
        started = null
    }
}
