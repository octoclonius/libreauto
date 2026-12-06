package io.github.octoclonius.libreauto.projection.display

import android.os.Binder
import android.util.Log
import io.github.octoclonius.libreauto.privileged.api.IPrivilegedService
import io.github.octoclonius.libreauto.projection.closeAll
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.privileged.call
import java.io.Closeable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

internal interface PrivateDisplay {
    val name: String
    val id: Int
    val input: DisplayInput
}

internal class PrivilegedInput(
    private val displays: List<PrivateDisplay>,
    private val targetPackage: String,
    private val privileged: PrivilegedServiceConnection,
) : Closeable {

    companion object {
        private const val TAG = "PrivilegedInput"
    }

    private val scope = CoroutineScope(Dispatchers.IO)
    private val lock = Any()
    private val token = Binder()
    private var current: IPrivilegedService? = null

    fun start() {
        scope.launch { privileged.service.collect(::follow) }
    }

    override fun close() {
        runBlocking { scope.coroutineContext.job.cancelAndJoin() }
        synchronized(lock) { release() }
    }

    private fun follow(service: IPrivilegedService?) {
        synchronized(lock) {
            if (service === current) return
            release()
            current = service ?: return
            displays.forEach { create(service, it) }
        }
    }

    private fun create(service: IPrivilegedService, display: PrivateDisplay) {
        val session =
            service.call("create the ${display.name} display's input session") {
                it.createInputSession(display.id, targetPackage, token)
            } ?: return
        display.input.onSessionCreated(session)
        Log.i(
            TAG,
            "The privileged service takes touches for the ${display.name} display ${display.id}",
        )
    }

    private fun release() {
        closeAll(TAG) {
            displays.forEach { display ->
                step("Releasing the ${display.name} display's input session") {
                    display.input.onSessionReleased()?.call(
                        "release the ${display.name} display's input session"
                    ) {
                        it.release()
                    }
                }
            }
        }
        current = null
    }
}
