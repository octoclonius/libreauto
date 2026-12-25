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
import io.github.octoclonius.libreauto.projection.trust.signer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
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
        val component: T,
        val name: String,
        val settings: ComponentName?,
    )

    internal class UnusableComponentException(override val message: String) : Exception(message)

    protected val packageManager: PackageManager = context.packageManager
    private val dataStore = jsonDataStore(context, name, PackageChoice.serializer().nullable, null)
    private val selection: Flow<PackageChoice?> = dataStore.data
    private val libreAutoSigner by lazy { packageManager.signer(context.packageName) }
    private val packagesChanged: Flow<Unit> = packageChanges(context).map {}.onStart { emit(Unit) }

    val holder: Flow<Holder<T>?> =
        combine(selection, packagesChanged) { selected, _ ->
                selected?.let(::holderOrNull) ?: defaultHolder()
            }
            .distinctUntilChanged()
            .flowOn(Dispatchers.IO)

    fun start() {
        externalScope.launch(Dispatchers.IO) {
            combine(selection, packagesChanged) { selected, _ -> selected }
                .collect { if (it != null && holderOrNull(it) == null) forget(it) }
        }
    }

    suspend fun options(): List<PackageOption> {
        val chosen = holder.first()?.component?.choice?.packageName
        return withContext(Dispatchers.IO) {
            declaringPackages()
                .mapNotNull {
                    packageManager.signer(it)?.let { signer -> PackageChoice(it, signer) }
                }
                .mapNotNull(::holderOrNull)
                .map {
                    val choice = it.component.choice
                    PackageOption(it.name, choice, isSelected = choice.packageName == chosen)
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
                component(choice, service),
                packageManager.getApplicationLabel(service.applicationInfo).toString(),
                settings(choice),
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
