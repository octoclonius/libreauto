package io.github.octoclonius.libreauto.projection.display

import android.app.PendingIntent
import android.view.Surface
import io.github.octoclonius.libreauto.privileged.api.ICarDisplaySession
import io.github.octoclonius.libreauto.projection.privileged.call
import java.io.Closeable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

internal class PrivilegedClusterDisplay(
    private val surface: Surface,
    private var layout: CarLayout,
    private val carDisplay: CarDisplay,
    private val blankActivity: PendingIntent,
    private val followTasks: suspend () -> Unit,
) : Closeable {

    private val lock = Any()
    private var isCreated = false
    private val job =
        CoroutineScope(Dispatchers.IO).launch {
            launch { followTasks() }
            carDisplay.session.collectLatest { if (it != null) show(it) }
        }

    override fun close() {
        runBlocking { job.cancelAndJoin() }
    }

    fun resize(layout: CarLayout) {
        synchronized(lock) {
            this.layout = layout
            if (!isCreated) return
            carDisplay.call("resize the cluster display") {
                it.resizeClusterDisplay(layout.appsSize)
            }
        }
    }

    private suspend fun show(session: ICarDisplaySession) {
        synchronized(lock) {
            session.call("create the cluster display") {
                it.createClusterDisplay(surface, layout.appsSize, blankActivity)
            } ?: return
            isCreated = true
        }
        try {
            awaitCancellation()
        } finally {
            synchronized(lock) {
                isCreated = false
                carDisplay.call("release the cluster display") { it.releaseClusterDisplay() }
            }
        }
    }
}
