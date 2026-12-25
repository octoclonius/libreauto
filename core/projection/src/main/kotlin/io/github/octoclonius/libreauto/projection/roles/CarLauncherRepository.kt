package io.github.octoclonius.libreauto.projection.roles

import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import io.github.octoclonius.libreauto.car.api.BIND_CAR_LAUNCHER_SERVICE
import io.github.octoclonius.libreauto.car.api.CAR_HOME_ACTIVITY_META_DATA
import io.github.octoclonius.libreauto.car.api.CAR_LAUNCHER_SERVICE_INTERFACE
import io.github.octoclonius.libreauto.projection.roles.CarLauncherRepository.CarLauncher
import io.github.octoclonius.libreauto.projection.trust.PackageChoice
import kotlinx.coroutines.CoroutineScope

class CarLauncherRepository(context: Context, externalScope: CoroutineScope) :
    CarComponentRepository<CarLauncher>(
        context,
        name = "car_launcher",
        role = "car launcher",
        CAR_LAUNCHER_SERVICE_INTERFACE,
        BIND_CAR_LAUNCHER_SERVICE,
        externalScope,
    ) {

    data class CarLauncher(
        override val choice: PackageChoice,
        override val service: ComponentName,
        val home: ComponentName,
    ) : CarComponent

    override fun component(choice: PackageChoice, service: ServiceInfo): CarLauncher {
        val packageName = choice.packageName
        val homeName =
            service.metaData?.getString(CAR_HOME_ACTIVITY_META_DATA)
                ?: invalid("${service.name} has no $CAR_HOME_ACTIVITY_META_DATA meta-data")
        val home =
            activity(ComponentName(packageName, className(packageName, homeName)))
                ?: invalid("No activity $homeName")
        carHomeDeclarationError(DeclaredComponent(home.exported, home.permission), home.launchMode)
            ?.let(::invalid)
        return CarLauncher(
            choice,
            ComponentName(packageName, service.name),
            ComponentName(packageName, home.name),
        )
    }

    private fun activity(component: ComponentName): ActivityInfo? =
        try {
            packageManager.getActivityInfo(component, 0)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }

    private fun className(packageName: String, name: String): String =
        if (name.startsWith('.')) packageName + name else name
}
