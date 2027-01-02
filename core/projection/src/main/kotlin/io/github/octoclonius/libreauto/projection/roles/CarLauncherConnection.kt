package io.github.octoclonius.libreauto.projection.roles

import android.content.Context
import android.os.IBinder
import android.os.Parcel
import android.util.Log
import io.github.octoclonius.libreauto.car.api.ICarLauncherService
import io.github.octoclonius.libreauto.car.api.ICarLauncherSession
import io.github.octoclonius.libreauto.projection.call
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

internal class CarLauncherConnection(
    context: Context,
    launcher: CarLauncher,
    private val carDensity: StateFlow<Int?>,
) :
    CarComponentConnection<ICarLauncherService>(
        context,
        "car launcher",
        launcher,
    ) {

    companion object {
        private const val TAG = "CarLauncherConnection"
    }

    private val _isAllAppsOpen = MutableStateFlow(false)
    val isAllAppsOpen: StateFlow<Boolean> = _isAllAppsOpen.asStateFlow()

    private val session =
        object : ICarLauncherSession.Stub() {
            override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
                checkComponentCaller(code, launcher.uid, "car launcher")
                return super.onTransact(code, data, reply, flags)
            }

            override fun notifyAllAppsOpenChanged(isOpen: Boolean) {
                _isAllAppsOpen.value = isOpen
            }
        }

    fun start(scope: CoroutineScope) {
        scope.launch { stayBound() }
        scope.launch(Dispatchers.Main.immediate) {
            whileStarted { service ->
                carDensity.filterNotNull().collect { densityDpi ->
                    service.call(peer, "take the car density") {
                        it.onCarDensityChanged(densityDpi)
                    }
                }
            }
        }
    }

    fun closeAllApps() {
        val service = started.value
        if (service == null) {
            Log.w(TAG, "Didn't close all apps: no car launcher session is running")
            return
        }
        service.call(peer, "close all apps") { it.closeAllApps() }
    }

    override fun asInterface(binder: IBinder): ICarLauncherService =
        ICarLauncherService.Stub.asInterface(binder)

    override fun startSession(service: ICarLauncherService) {
        service.startSession(session)
    }

    override fun onStopped() {
        _isAllAppsOpen.value = false
    }
}
