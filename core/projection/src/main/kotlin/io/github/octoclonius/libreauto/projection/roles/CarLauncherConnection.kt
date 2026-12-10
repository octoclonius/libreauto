package io.github.octoclonius.libreauto.projection.roles

import android.content.Context
import android.os.IBinder
import io.github.octoclonius.libreauto.car.api.CAR_API_VERSION
import io.github.octoclonius.libreauto.car.api.ICarLauncherService
import io.github.octoclonius.libreauto.projection.call
import io.github.octoclonius.libreauto.projection.roles.CarLauncherRepository.CarLauncher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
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
        launcher.service,
        launcher.signer,
    ) {

    fun start(scope: CoroutineScope) {
        scope.launch(Dispatchers.Main.immediate) {
            bind()
            started.collectLatest { service ->
                if (service == null) return@collectLatest
                carDensity.filterNotNull().distinctUntilChanged().collect { densityDpi ->
                    service.call(peer, "take the car density") {
                        it.onCarDensityChanged(densityDpi)
                    }
                }
            }
        }
    }

    override fun asInterface(binder: IBinder): ICarLauncherService =
        ICarLauncherService.Stub.asInterface(binder)

    override fun apiVersion(service: ICarLauncherService): Int = service.apiVersion

    override fun startSession(service: ICarLauncherService) {
        service.startSession(CAR_API_VERSION)
    }

    override fun endSession(service: ICarLauncherService) {
        service.endSession()
    }
}
