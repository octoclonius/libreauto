package io.github.octoclonius.libreauto.projection.roles

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.util.Log
import io.github.octoclonius.libreauto.datastore.jsonDataStore
import io.github.octoclonius.libreauto.packages.packageChanges
import io.github.octoclonius.libreauto.projection.trust.PackageChoice
import io.github.octoclonius.libreauto.projection.trust.PackageOption
import io.github.octoclonius.libreauto.projection.trust.isSignedWith
import io.github.octoclonius.libreauto.projection.trust.packageOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.nullable

abstract class CarComponentRepository<T>
internal constructor(
    context: Context,
    name: String,
    private val role: String,
    private val serviceAction: String,
    private val bindPermission: String,
    private val externalScope: CoroutineScope,
) {

    private companion object {
        const val TAG = "CarComponentRepository"
    }

    sealed interface ResolveResult<out T> {
        class Success<T>(val component: T, val name: String, val settings: ComponentName?) :
            ResolveResult<T>

        class Error(val error: CarComponentError) : ResolveResult<Nothing>
    }

    internal class UnusableComponentException(
        val error: CarComponentError,
        override val message: String,
    ) : Exception(message)

    protected val packageManager: PackageManager = context.packageManager
    private val dataStore = jsonDataStore(context, name, PackageChoice.serializer().nullable, null)

    val selection: Flow<PackageChoice?> = dataStore.data

    val selectedPackageChanges: Flow<Unit> =
        packageChanges(context).filter { it == selection.first()?.packageName }.map {}

    suspend fun options(): List<PackageOption> {
        val chosen = selection.first()
        return withContext(Dispatchers.IO) {
            packageManager.packageOptions(
                packageManager.queryIntentServices(Intent(serviceAction), 0).map {
                    it.serviceInfo.applicationInfo
                },
                chosen,
            )
        }
    }

    suspend fun select(choice: PackageChoice?) {
        externalScope.launch { dataStore.updateData { choice } }.join()
    }

    internal suspend fun resolveOrNull(choice: PackageChoice): T? =
        when (val result = resolve(choice)) {
            is ResolveResult.Success -> result.component
            is ResolveResult.Error -> null
        }

    suspend fun resolve(choice: PackageChoice): ResolveResult<T> =
        withContext(Dispatchers.IO) {
            try {
                val service = service(choice)
                val label = packageManager.getApplicationLabel(service.applicationInfo).toString()
                ResolveResult.Success(component(choice, service), label, settings(choice))
            } catch (e: UnusableComponentException) {
                Log.w(TAG, "Can't use ${choice.packageName} as the $role: ${e.message}")
                ResolveResult.Error(e.error)
            }
        }

    internal abstract fun component(choice: PackageChoice, service: ServiceInfo): T

    internal fun invalid(message: String): Nothing =
        throw UnusableComponentException(CarComponentError.INVALID, message)

    private fun settings(choice: PackageChoice): ComponentName? =
        packageManager
            .queryIntentActivities(
                Intent(Intent.ACTION_APPLICATION_PREFERENCES).setPackage(choice.packageName),
                0,
            )
            .firstOrNull { it.activityInfo.exported && it.activityInfo.permission == null }
            ?.activityInfo
            ?.let { ComponentName(it.packageName, it.name) }

    private fun service(choice: PackageChoice): ServiceInfo {
        val packageName = choice.packageName
        try {
            packageManager.getApplicationInfo(packageName, 0)
        } catch (_: PackageManager.NameNotFoundException) {
            throw UnusableComponentException(CarComponentError.NOT_INSTALLED, "Not installed")
        }
        if (!packageManager.isSignedWith(packageName, choice.signer)) {
            throw UnusableComponentException(
                CarComponentError.SIGNED_WITH_ANOTHER_KEY,
                "Signed with another key",
            )
        }
        val service =
            packageManager
                .queryIntentServices(
                    Intent(serviceAction).setPackage(packageName),
                    PackageManager.GET_META_DATA,
                )
                .firstOrNull()
                ?.serviceInfo ?: invalid("No $serviceAction service")
        serviceDeclarationError(
                DeclaredComponent(service.exported, service.permission),
                bindPermission,
            )
            ?.let(::invalid)
        return service
    }
}
