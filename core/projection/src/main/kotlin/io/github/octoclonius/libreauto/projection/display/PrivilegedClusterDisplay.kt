package io.github.octoclonius.libreauto.projection.display

import android.app.PendingIntent
import android.view.Surface
import io.github.octoclonius.libreauto.car.api.height
import io.github.octoclonius.libreauto.car.api.width
import io.github.octoclonius.libreauto.privileged.api.ICarDisplaySession
import io.github.octoclonius.libreauto.projection.privileged.call
import java.io.Closeable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

internal class PrivilegedClusterDisplay(
    private val surface: Surface,
    private var layout: CarLayout,
    private val carDisplay: CarDisplay,
    private val blankActivity: PendingIntent,
) : Closeable {

    private val scope = CoroutineScope(Dispatchers.IO)
    private val lock = Any()
    private var isCreated = false

    fun start() {
        scope.launch { carDisplay.session.collect(::follow) }
    }

    override fun close() {
        runBlocking { scope.coroutineContext.job.cancelAndJoin() }
        synchronized(lock) {
            if (isCreated) {
                carDisplay.call("release the cluster display") { it.releaseClusterDisplay() }
            }
            isCreated = false
        }
    }

    fun resize(layout: CarLayout) {
        synchronized(lock) {
            this.layout = layout
            if (!isCreated) return
            carDisplay.call("resize the cluster display") {
                it.resizeClusterDisplay(layout.apps.width, layout.apps.height, layout.appsDensity)
            }
        }
    }

    private fun follow(session: ICarDisplaySession?) {
        synchronized(lock) {
            isCreated =
                session?.call("create the cluster display") {
                    it.createClusterDisplay(
                        surface,
                        layout.apps.width,
                        layout.apps.height,
                        layout.appsDensity,
                        blankActivity,
                    )
                } != null
        }
    }
}
