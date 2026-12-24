package io.github.octoclonius.libreauto.projection.display

import android.util.Log
import android.view.Surface
import io.github.octoclonius.libreauto.car.api.height
import io.github.octoclonius.libreauto.car.api.width
import io.github.octoclonius.libreauto.privileged.api.DisplayTask
import io.github.octoclonius.libreauto.privileged.api.ICarDisplaySession
import io.github.octoclonius.libreauto.privileged.api.IDisplayTaskListener
import io.github.octoclonius.libreauto.privileged.api.IPrivilegedService
import io.github.octoclonius.libreauto.privileged.api.NO_TASK
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.privileged.call
import io.github.octoclonius.libreauto.projection.tasks.CarTasks
import io.github.octoclonius.libreauto.projection.tasks.OpenTasks
import java.io.Closeable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

internal class PrivilegedCarDisplay(
    private val surface: Surface,
    private var layout: CarLayout,
    private val privileged: PrivilegedServiceConnection,
    private val carDisplay: CarDisplay,
    private val carTasks: CarTasks,
) : Closeable {

    companion object {
        private const val TAG = "PrivilegedCarDisplay"
    }

    private val scope = CoroutineScope(Dispatchers.IO)
    private val lock = Any()
    private var current: CreatedDisplay? = null

    fun start() {
        scope.launch { privileged.service.collect(::follow) }
    }

    override fun close() {
        runBlocking { scope.coroutineContext.job.cancelAndJoin() }
        synchronized(lock) { release() }
    }

    fun resize(layout: CarLayout) {
        synchronized(lock) {
            this.layout = layout
            val display = current ?: return
            val apps = layout.apps
            display.session.call("resize the car display") {
                it.resize(apps.width, apps.height, layout.appsDensity)
            } ?: return
            Log.i(
                TAG,
                "Resized the car display ${display.id} to ${apps.width}x${apps.height} at " +
                    "${layout.appsDensity} dpi",
            )
        }
    }

    private suspend fun follow(service: IPrivilegedService?) {
        if (service == null) Log.i(TAG, "No car display while the privileged service isn't running")
        val remembered = carTasks.savedOpenTasks()
        synchronized(lock) {
            release()
            current = service?.let { create(it, remembered) }
        }
    }

    private fun create(service: IPrivilegedService, remembered: OpenTasks): CreatedDisplay? {
        val home = carDisplay.home.component
        val listener = carTasks.listener(home.packageName)
        val openTasks =
            remembered.tasks.map {
                DisplayTask(it.taskId, it.packageName, it.taskId == remembered.clusterTaskId)
            }
        val created =
            service.call("create the car display") {
                it.createDisplay(
                    surface,
                    layout.apps.width,
                    layout.apps.height,
                    layout.appsDensity,
                    home,
                    carTasks.systemUiPackage,
                    openTasks.toTypedArray(),
                    remembered.frontTaskId ?: NO_TASK,
                    listener,
                )
            }
        val id = created?.call("read the car display's id") { it.displayId }
        if (created == null || id == null) {
            created?.call("release the car display") { it.release() }
            carTasks.onReleased(listener)
            return null
        }
        Log.i(
            TAG,
            "The privileged service created the car display $id; tasks to bring back: $openTasks",
        )
        carDisplay.onCreated(created, id, layout.format.density)
        return CreatedDisplay(id, created, listener)
    }

    private fun release() {
        val released = current ?: return
        current = null
        carDisplay.onReleased(released.id)
        carTasks.onReleased(released.tasks)
        released.session.call("release the car display ${released.id}") { it.release() } ?: return
        Log.i(TAG, "Released the car display ${released.id}")
    }
}

private class CreatedDisplay(
    val id: Int,
    val session: ICarDisplaySession,
    val tasks: IDisplayTaskListener,
)
