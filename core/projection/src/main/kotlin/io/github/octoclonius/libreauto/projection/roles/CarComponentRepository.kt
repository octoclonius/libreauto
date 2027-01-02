package io.github.octoclonius.libreauto.projection.roles

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import io.github.octoclonius.libreauto.car.api.DEFAULT_MIN_CAR_API_LEVEL
import io.github.octoclonius.libreauto.car.api.LATEST_CAR_API_LEVEL_META_DATA
import io.github.octoclonius.libreauto.car.api.MIN_CAR_API_LEVEL_META_DATA
import io.github.octoclonius.libreauto.projection.trust.PackageChoice
import io.github.octoclonius.libreauto.projection.trust.settingsActivity
import kotlinx.coroutines.CoroutineScope

abstract class CarComponentRepository<T : CarComponent>
internal constructor(
    context: Context,
    name: String,
    role: String,
    private val serviceAction: String,
    private val bindPermission: String,
    externalScope: CoroutineScope,
) : RoleRepository<CarComponentRepository.Holder<T>>(context, name, role, externalScope) {

    data class Holder<out T : CarComponent>(
        override val choice: PackageChoice,
        override val name: String,
        override val settings: ComponentName?,
        val state: State<T>,
    ) : RoleHolder {
        sealed interface State<out T> {
            data class Usable<out T>(val component: T) : State<T>

            data object ComponentOutdated : State<Nothing>

            data object AppOutdated : State<Nothing>
        }
    }

    private val libreAutoLevels by lazy {
        carApiLevels(
            packageManager.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
        )
    }

    internal abstract fun component(choice: PackageChoice, service: ServiceInfo): T

    override fun declaringPackages(): List<String> =
        packageManager
            .queryIntentServices(Intent(serviceAction), 0)
            .map { it.serviceInfo.packageName }
            .distinct()

    override fun holderFor(choice: PackageChoice): Holder<T> {
        val service =
            packageManager
                .queryIntentServices(
                    Intent(serviceAction).setPackage(choice.packageName),
                    PackageManager.GET_META_DATA,
                )
                .firstOrNull()
                ?.serviceInfo ?: invalid("No $serviceAction service")
        return Holder(
            choice,
            packageManager.getApplicationLabel(service.applicationInfo).toString(),
            packageManager.settingsActivity(choice.packageName),
            state(choice, service),
        )
    }

    private fun state(choice: PackageChoice, service: ServiceInfo): Holder.State<T> {
        val levels = carApiLevels(service.applicationInfo)
        return when {
            levels.isTooOldFor(libreAutoLevels) -> Holder.State.ComponentOutdated
            libreAutoLevels.isTooOldFor(levels) -> Holder.State.AppOutdated
            else -> {
                serviceDeclarationError(
                        DeclaredComponent(service.exported, service.permission),
                        bindPermission,
                    )
                    ?.let(::invalid)
                Holder.State.Usable(component(choice, service))
            }
        }
    }

    private fun carApiLevels(application: ApplicationInfo): CarApiLevels =
        CarApiLevels(
            min =
                carApiLevel(application, MIN_CAR_API_LEVEL_META_DATA) ?: DEFAULT_MIN_CAR_API_LEVEL,
            latest =
                carApiLevel(application, LATEST_CAR_API_LEVEL_META_DATA)
                    ?: invalid("No $LATEST_CAR_API_LEVEL_META_DATA meta-data"),
        )

    private fun carApiLevel(application: ApplicationInfo, name: String): Int? =
        application.metaData?.getInt(name)?.takeIf { it > 0 }
}
