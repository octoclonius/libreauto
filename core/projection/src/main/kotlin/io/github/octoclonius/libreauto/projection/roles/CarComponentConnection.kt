package io.github.octoclonius.libreauto.projection.roles

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Handler
import android.os.IBinder
import android.os.IInterface
import android.os.Looper
import android.util.Log
import io.github.octoclonius.libreauto.projection.call
import io.github.octoclonius.libreauto.projection.trust.isSignedWith
import java.io.Closeable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest

internal abstract class CarComponentConnection<S : IInterface>(
    private val context: Context,
    private val role: String,
    private val component: CarComponent,
) : Closeable {

    companion object {
        private const val TAG = "CarComponentConnection"
    }

    protected val peer = "The $role"
    private val main = Handler(Looper.getMainLooper())
    private val _started = MutableStateFlow<S?>(null)
    protected val started: StateFlow<S?> = _started.asStateFlow()
    private var isRegistered = false

    private val connection =
        object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, binder: IBinder) {
                if (
                    !context.packageManager.isSignedWith(name.packageName, component.choice.signer)
                ) {
                    Log.w(TAG, "${name.packageName} is now signed with another key")
                    unbind()
                    return
                }
                val connected = asInterface(binder)
                connected.call(peer, "start its session") { startSession(it) } ?: return
                Log.i(TAG, "Connected the $role ${name.flattenToShortString()}")
                _started.value = connected
            }

            override fun onServiceDisconnected(name: ComponentName) {
                Log.w(TAG, "The $role ${name.flattenToShortString()} disconnected")
                stop()
            }

            override fun onBindingDied(name: ComponentName) {
                Log.w(
                    TAG,
                    "The binding to the $role ${name.flattenToShortString()} died; binding again",
                )
                unbind()
                bind()
            }

            override fun onNullBinding(name: ComponentName) {
                Log.w(TAG, "The $role ${name.flattenToShortString()} has no binder for LibreAuto")
            }
        }

    protected abstract fun asInterface(binder: IBinder): S

    protected open fun startSession(service: S) {}

    protected open fun endSession(service: S) {}

    protected open fun onStopped() {}

    protected suspend fun whileStarted(block: suspend (service: S) -> Unit) {
        started.collectLatest { if (it != null) block(it) }
    }

    protected fun bind() {
        isRegistered = true
        val isBound =
            context.bindService(
                Intent().setComponent(component.service),
                connection,
                Context.BIND_AUTO_CREATE,
            )
        if (!isBound) Log.w(TAG, "Couldn't bind the $role ${component.service}")
    }

    override fun close() {
        main.post {
            started.value?.call(peer, "end its session") { endSession(it) }
            unbind()
        }
    }

    private fun stop() {
        _started.value = null
        onStopped()
    }

    private fun unbind() {
        stop()
        if (isRegistered) context.unbindService(connection)
        isRegistered = false
    }
}
