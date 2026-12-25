package io.github.octoclonius.libreauto.projection.roles

import android.content.ComponentName
import android.content.Context
import android.content.pm.ServiceInfo
import io.github.octoclonius.libreauto.car.api.BIND_CAR_SYSTEM_UI_SERVICE
import io.github.octoclonius.libreauto.car.api.CAR_SYSTEM_UI_SERVICE_INTERFACE
import io.github.octoclonius.libreauto.projection.roles.CarSystemUiRepository.CarSystemUi
import io.github.octoclonius.libreauto.projection.trust.PackageChoice
import kotlinx.coroutines.CoroutineScope

class CarSystemUiRepository(context: Context, externalScope: CoroutineScope) :
    CarComponentRepository<CarSystemUi>(
        context,
        name = "car_system_ui",
        role = "car system UI",
        CAR_SYSTEM_UI_SERVICE_INTERFACE,
        BIND_CAR_SYSTEM_UI_SERVICE,
        externalScope,
    ) {

    data class CarSystemUi(
        override val choice: PackageChoice,
        override val service: ComponentName,
        val uid: Int,
    ) : CarComponent

    override fun component(choice: PackageChoice, service: ServiceInfo): CarSystemUi =
        CarSystemUi(
            choice,
            ComponentName(choice.packageName, service.name),
            service.applicationInfo.uid,
        )
}
