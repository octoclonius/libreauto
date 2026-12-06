package io.github.octoclonius.libreauto.projection.roles

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import io.github.octoclonius.libreauto.car.api.CAR_API_VERSION
import io.github.octoclonius.libreauto.car.api.ICarLauncherService
import io.github.octoclonius.libreauto.projection.call
import io.github.octoclonius.libreauto.projection.roles.CarLauncherRepository.CarLauncher
import io.github.octoclonius.libreauto.projection.trust.isSignedWith
import java.io.Closeable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

internal class CarLauncherConnection(
    private val context: Context,
    private val launcher: CarLauncher,
    private val carDensity: StateFlow<Int?>,
) : Closeable {

    private companion object {
        const val TAG = "CarLauncherConnection"
        const val PEER = "The car launcher"
    }

    private val main = Handler(Looper.getMainLooper())
    private var service: ICarLauncherService? = null
    private var isBound = false

    private val connection =
        object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, binder: IBinder) {
                if (!context.packageManager.isSignedWith(name.packageName, launcher.signer)) {
                    Log.w(TAG, "${name.packageName} is now signed with another key")
                    unbind()
                    return
                }
                val connected = ICarLauncherService.Stub.asInterface(binder)
                val apiVersion =
                    connected.call(PEER, "tell its API version") { it.apiVersion } ?: return
                Log.i(
                    TAG,
                    "Connected to the car launcher ${name.flattenToShortString()}, API $apiVersion",
                )
                service = connected
                connected.call(PEER, "start its session") { it.startSession(CAR_API_VERSION) }
                carDensity.value?.let(::sendCarDensity)
            }

            override fun onServiceDisconnected(name: ComponentName) {
                Log.w(TAG, "The car launcher ${name.flattenToShortString()} disconnected")
                service = null
            }

            override fun onBindingDied(name: ComponentName) {
                Log.w(TAG, "The car launcher ${name.flattenToShortString()} died; binding again")
                unbind()
                bind()
            }

            override fun onNullBinding(name: ComponentName) {
                Log.w(
                    TAG,
                    "The car launcher ${name.flattenToShortString()} has no binder for LibreAuto",
                )
            }
        }

    fun start(scope: CoroutineScope) {
        scope.launch(Dispatchers.Main.immediate) {
            bind()
            carDensity.filterNotNull().distinctUntilChanged().collect(::sendCarDensity)
        }
    }

    override fun close() {
        main.post {
            service?.call(PEER, "end its session") { it.endSession() }
            unbind()
        }
    }

    private fun bind() {
        isBound =
            context.bindService(
                Intent().setComponent(launcher.service),
                connection,
                Context.BIND_AUTO_CREATE,
            )
        if (!isBound) Log.w(TAG, "Couldn't bind the car launcher ${launcher.service}")
    }

    private fun unbind() {
        service = null
        if (isBound) context.unbindService(connection)
        isBound = false
    }

    private fun sendCarDensity(densityDpi: Int) {
        service?.call(PEER, "take the car density") { it.onCarDensityChanged(densityDpi) }
    }
}
