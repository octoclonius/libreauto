package io.github.octoclonius.libreauto.projection.roles

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import io.github.octoclonius.libreauto.car.api.CarLauncherContract
import io.github.octoclonius.libreauto.projection.trust.PackageChoice
import kotlinx.coroutines.CoroutineScope

class CarLauncherRepository(context: Context, externalScope: CoroutineScope) :
    CarComponentRepository<CarLauncher>(
        context,
        name = "car_launcher",
        role = "car launcher",
        CarLauncherContract.SERVICE_INTERFACE,
        CarLauncherContract.BIND_PERMISSION,
        externalScope,
    ) {

    override fun component(choice: PackageChoice, service: ServiceInfo): CarLauncher {
        val packageName = choice.packageName
        val home =
            packageManager
                .queryIntentActivities(
                    Intent(CarLauncherContract.ACTION_CAR_HOME).setPackage(packageName),
                    0,
                )
                .firstOrNull()
                ?.activityInfo ?: invalid("No ${CarLauncherContract.ACTION_CAR_HOME} activity")
        carHomeDeclarationError(DeclaredComponent(home.exported, home.permission), home.launchMode)
            ?.let(::invalid)
        return CarLauncher(
            choice,
            ComponentName(packageName, service.name),
            service.applicationInfo.uid,
            ComponentName(packageName, home.name),
        )
    }
}
