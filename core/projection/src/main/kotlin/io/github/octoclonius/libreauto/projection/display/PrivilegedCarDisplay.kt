package io.github.octoclonius.libreauto.projection.display

import android.util.Log
import android.view.Surface
import io.github.octoclonius.libreauto.privileged.api.CarDisplayConfig
import io.github.octoclonius.libreauto.privileged.api.DisplayTask
import io.github.octoclonius.libreauto.privileged.api.ICarDisplaySession
import io.github.octoclonius.libreauto.privileged.api.IDisplayTaskListener
import io.github.octoclonius.libreauto.privileged.api.IPrivilegedService
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.privileged.call
import io.github.octoclonius.libreauto.projection.tasks.CarTasks
import io.github.octoclonius.libreauto.projection.tasks.SavedTasks
import java.io.Closeable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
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

    private val lock = Any()
    private val job =
        CoroutineScope(Dispatchers.IO).launch { privileged.whileRunning("car display", ::show) }

    override fun close() {
        runBlocking { job.cancelAndJoin() }
    }

    fun resize(layout: CarLayout) {
        synchronized(lock) {
            this.layout = layout
            carDisplay.call("resize the car display") { it.resize(layout.appsSize) } ?: return
            Log.i(TAG, "Resized the car display to ${layout.appsSize}")
        }
    }

    private suspend fun show(service: IPrivilegedService) {
        val saved = carTasks.savedTasks()
        val listener = carTasks.listener(carDisplay.home.component.packageName)
        val session = create(service, saved, listener)
        if (session == null) {
            carTasks.onReleased(listener)
            return
        }
        try {
            awaitCancellation()
        } finally {
            release(session, listener)
        }
    }

    private fun create(
        service: IPrivilegedService,
        saved: SavedTasks,
        listener: IDisplayTaskListener,
    ): ICarDisplaySession? =
        synchronized(lock) {
            val savedTasks =
                saved.tasks.map {
                    DisplayTask(it.taskId, it.packageName, it.taskId == saved.clusterTaskId)
                }
            val session =
                service.call("create the car display") {
                    it.createDisplay(
                        surface,
                        CarDisplayConfig(
                            layout.appsSize,
                            carDisplay.home.component,
                            carTasks.systemUiPackage,
                            savedTasks,
                            saved.frontTaskId,
                        ),
                        listener,
                    )
                } ?: return null
            Log.i(
                TAG,
                "The privileged service created the car display; tasks to bring back: $savedTasks",
            )
            carDisplay.onCreated(session)
            session
        }

    private fun release(session: ICarDisplaySession, listener: IDisplayTaskListener) {
        synchronized(lock) {
            carDisplay.onReleased()
            carTasks.onReleased(listener)
            session.call("release the car display") { it.release() } ?: return
            Log.i(TAG, "Released the car display")
        }
    }
}
