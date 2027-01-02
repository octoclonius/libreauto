package io.github.octoclonius.libreauto.projection.roles

import android.content.ComponentName
import android.content.Context
import android.content.pm.ServiceInfo
import io.github.octoclonius.libreauto.car.api.CarSystemUiContract
import io.github.octoclonius.libreauto.projection.trust.PackageChoice
import kotlinx.coroutines.CoroutineScope

class CarSystemUiRepository(context: Context, externalScope: CoroutineScope) :
    CarComponentRepository<CarSystemUi>(
        context,
        name = "car_system_ui",
        role = "car system UI",
        CarSystemUiContract.SERVICE_INTERFACE,
        CarSystemUiContract.BIND_PERMISSION,
        externalScope,
    ) {

    override fun component(choice: PackageChoice, service: ServiceInfo): CarSystemUi =
        CarSystemUi(
            choice,
            ComponentName(choice.packageName, service.name),
            service.applicationInfo.uid,
        )
}
