package io.github.octoclonius.libreauto.projection.roles

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.util.Log
import io.github.octoclonius.libreauto.car.api.LATEST_CAR_API_LEVEL_META_DATA
import io.github.octoclonius.libreauto.car.api.MIN_CAR_API_LEVEL_META_DATA
import io.github.octoclonius.libreauto.datastore.jsonDataStore
import io.github.octoclonius.libreauto.projection.trust.PackageChoice
import io.github.octoclonius.libreauto.projection.trust.PackageOption
import io.github.octoclonius.libreauto.projection.trust.isSignedWith
import io.github.octoclonius.libreauto.projection.trust.signer
import io.github.octoclonius.libreauto.triggers.packageTriggers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.nullable

abstract class CarComponentRepository<T : CarComponent>
internal constructor(
    context: Context,
    name: String,
    private val role: String,
    private val serviceAction: String,
    private val bindPermission: String,
    private val externalScope: CoroutineScope,
) {

    companion object {
        private const val TAG = "CarComponentRepository"
    }

    data class Holder<out T : CarComponent>(
        val choice: PackageChoice,
        val name: String,
        val settings: ComponentName?,
        val state: State<T>,
    ) {
        sealed interface State<out T> {
            data class Usable<out T>(val component: T) : State<T>

            data object ComponentOutdated : State<Nothing>

            data object AppOutdated : State<Nothing>
        }
    }

    internal class UnusableComponentException(override val message: String) : Exception(message)

    protected val packageManager: PackageManager = context.packageManager
    private val dataStore = jsonDataStore(context, name, PackageChoice.serializer().nullable, null)
    private val libreAutoSigner by lazy { packageManager.signer(context.packageName) }
    private val libreAutoLevels by lazy {
        carApiLevels(
            packageManager.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
        )
    }

    val holder: Flow<Holder<T>?> =
        combine(dataStore.data, packageTriggers(context)) { selected, _ ->
                val chosen = selected?.let(::holderOrNull)
                if (selected != null && chosen == null) forget(selected)
                chosen ?: defaultHolder()
            }
            .distinctUntilChanged()
            .flowOn(Dispatchers.IO)

    suspend fun options(): List<PackageOption> {
        val chosen = holder.first()?.choice?.packageName
        return withContext(Dispatchers.IO) {
            declaringPackages()
                .mapNotNull {
                    packageManager.signer(it)?.let { signer -> PackageChoice(it, signer) }
                }
                .mapNotNull(::holderOrNull)
                .map {
                    PackageOption(it.name, it.choice, isSelected = it.choice.packageName == chosen)
                }
                .sortedBy { it.name }
        }
    }

    suspend fun select(choice: PackageChoice?) {
        externalScope.launch { dataStore.updateData { choice } }.join()
    }

    internal abstract fun component(choice: PackageChoice, service: ServiceInfo): T

    internal fun invalid(message: String): Nothing = throw UnusableComponentException(message)

    private fun settings(choice: PackageChoice): ComponentName? =
        packageManager
            .queryIntentActivities(
                Intent(Intent.ACTION_APPLICATION_PREFERENCES).setPackage(choice.packageName),
                0,
            )
            .firstOrNull { it.activityInfo.exported && it.activityInfo.permission == null }
            ?.activityInfo
            ?.let { ComponentName(it.packageName, it.name) }

    private suspend fun forget(selected: PackageChoice) {
        Log.i(TAG, "Forgot the $role ${selected.packageName}: it can't be used anymore")
        dataStore.updateData { saved -> saved.takeUnless { it == selected } }
    }

    private fun holderOrNull(choice: PackageChoice): Holder<T>? =
        try {
            val service = service(choice)
            Holder(
                choice,
                packageManager.getApplicationLabel(service.applicationInfo).toString(),
                settings(choice),
                state(choice, service),
            )
        } catch (e: UnusableComponentException) {
            Log.w(TAG, "Can't use ${choice.packageName} as the $role: ${e.message}")
            null
        }

    private fun defaultHolder(): Holder<T>? {
        val signer = libreAutoSigner ?: return null
        return declaringPackages()
            .singleOrNull { packageManager.isSignedWith(it, signer) }
            ?.let { holderOrNull(PackageChoice(it, signer)) }
    }

    private fun declaringPackages(): List<String> =
        packageManager
            .queryIntentServices(Intent(serviceAction), 0)
            .map { it.serviceInfo.packageName }
            .distinct()

    private fun service(choice: PackageChoice): ServiceInfo {
        val packageName = choice.packageName
        if (!packageManager.isSignedWith(packageName, choice.signer)) {
            invalid("Not installed, or signed with another key")
        }
        return packageManager
            .queryIntentServices(
                Intent(serviceAction).setPackage(packageName),
                PackageManager.GET_META_DATA,
            )
            .firstOrNull()
            ?.serviceInfo ?: invalid("No $serviceAction service")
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
            min = carApiLevel(application, MIN_CAR_API_LEVEL_META_DATA),
            latest = carApiLevel(application, LATEST_CAR_API_LEVEL_META_DATA),
        )

    private fun carApiLevel(application: ApplicationInfo, name: String): Int =
        application.metaData?.getInt(name)?.takeIf { it > 0 } ?: invalid("No $name meta-data")
}
