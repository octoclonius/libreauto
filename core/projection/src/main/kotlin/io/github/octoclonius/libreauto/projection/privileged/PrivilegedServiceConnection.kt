package io.github.octoclonius.libreauto.projection.privileged

import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.IBinder
import android.os.IInterface
import android.util.Log
import eu.darken.porter.sdk.PermissionState
import eu.darken.porter.sdk.Porter
import eu.darken.porter.sdk.PorterConnection
import eu.darken.porter.sdk.PorterConnectionState
import eu.darken.porter.sdk.UserServiceArgs
import io.github.octoclonius.libreauto.privileged.api.IPrivilegedService
import io.github.octoclonius.libreauto.projection.call
import io.github.octoclonius.libreauto.projection.describe
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceState.Failed
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal fun <B : IInterface, T> B.call(action: String, block: (B) -> T): T? =
    call("The privileged service", action, block)

class PrivilegedServiceConnection(
    context: Context,
    service: ComponentName,
    private val externalScope: CoroutineScope,
) {

    companion object {
        private const val TAG = "PrivilegedServiceConnection"
        private const val PROCESS_NAME_SUFFIX = "privileged"
    }

    private val _state = MutableStateFlow<PrivilegedServiceState>(PrivilegedServiceState.Stopped)
    val state: StateFlow<PrivilegedServiceState> = _state.asStateFlow()

    private val _service = MutableStateFlow<IPrivilegedService?>(null)
    internal val service: StateFlow<IPrivilegedService?> = _service.asStateFlow()

    private val args =
        UserServiceArgs(
            componentName = service,
            processNameSuffix = PROCESS_NAME_SUFFIX,
            version = versionCode(context),
            debuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0,
        )
    private val retries = MutableStateFlow(0)

    fun start() {
        externalScope.launch {
            Porter.state.collectLatest { porter ->
                when (porter) {
                    PorterConnectionState.Disconnected -> publish(PrivilegedServiceState.Stopped)
                    is PorterConnectionState.Incompatible ->
                        publish(
                            Failed(
                                if (porter.incompatibility.serverTooOld) {
                                    Failed.Reason.PorterOutdated
                                } else {
                                    Failed.Reason.AppOutdated
                                }
                            )
                        )
                    is PorterConnectionState.Connected -> serve(porter.connection)
                }
            }
        }
    }

    internal fun <T> call(action: String, block: (IPrivilegedService) -> T): T? {
        val current = service.value
        if (current == null) {
            Log.w(TAG, "Couldn't $action while the privileged service isn't running")
            return null
        }
        return current.call(action, block)
    }

    internal suspend fun whileRunning(
        use: String,
        block: suspend (service: IPrivilegedService) -> Unit,
    ) {
        service.collectLatest {
            if (it == null) Log.i(TAG, "No $use while the privileged service isn't running")
            else block(it)
        }
    }

    fun retry() {
        if (state.value is Failed) retries.update { it + 1 }
    }

    fun requestPermission() {
        if (state.value != PrivilegedServiceState.PermissionNeeded) return
        val connection = Porter.connection.value ?: return
        externalScope.launch {
            porterCall("ask for its permission") { connection.requestPermission() }
        }
    }

    private suspend fun serve(connection: PorterConnection) {
        connection.permission.collectLatest { permission ->
            when (permission) {
                PermissionState.Granted -> retries.collectLatest { bind(connection) }
                is PermissionState.Denied ->
                    publish(
                        if (permission.permanentlyDenied) {
                            Failed(Failed.Reason.PermissionDenied)
                        } else {
                            PrivilegedServiceState.PermissionNeeded
                        }
                    )
            }
        }
    }

    private suspend fun bind(connection: PorterConnection) {
        publish(PrivilegedServiceState.Connecting)
        Log.i(TAG, "Binding the privileged service")
        var isUsable = true
        val failure =
            porterCall("bind the privileged service") {
                connection
                    .userService(args)
                    .takeWhile { binder -> connected(binder).also { isUsable = it } }
                    .collect()
            }
        if (!isUsable)
            porterCall("stop the privileged service") { connection.stopUserService(args) }
        if (Porter.connection.value !== connection) return
        if (failure == null) Log.w(TAG, "The privileged service stopped")
        publish(
            Failed(
                failure?.let { Failed.Reason.Error(describe(it)) } ?: Failed.Reason.ServiceStopped
            )
        )
    }

    private fun connected(binder: IBinder): Boolean {
        val service = IPrivilegedService.Stub.asInterface(binder)
        val uid = service.call("report its uid") { it.uid } ?: return false
        Log.i(TAG, "Connected to the privileged service running as uid $uid")
        publish(PrivilegedServiceState.Running, service)
        return true
    }

    private fun publish(state: PrivilegedServiceState, service: IPrivilegedService? = null) {
        _service.value = service
        _state.value = state
    }

    private inline fun porterCall(action: String, block: () -> Unit): RuntimeException? =
        try {
            block()
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: RuntimeException) {
            Log.w(TAG, "Porter couldn't $action", e)
            e
        }
}

private fun versionCode(context: Context): Int =
    context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode.toInt()
