package io.github.octoclonius.libreauto.projection.roles

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.util.Log
import io.github.octoclonius.libreauto.car.api.CAR_HOME_ACTIVITY_META_DATA
import io.github.octoclonius.libreauto.car.api.CAR_LAUNCHER_SERVICE_INTERFACE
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

class CarLauncherRepository(
    context: Context,
    private val externalScope: CoroutineScope,
) {

    private companion object {
        const val TAG = "CarLauncherRepository"
        const val NAME = "car_launcher"
    }

    class CarLauncher(
        val name: String,
        val service: ComponentName,
        val home: ComponentName,
        val signer: ByteArray,
    )

    sealed interface ResolveResult {
        class Success(val launcher: CarLauncher) : ResolveResult

        class Error(val error: CarLauncherError) : ResolveResult
    }

    private class UnusableLauncherException(
        val error: CarLauncherError,
        override val message: String,
    ) : Exception(message)

    private val packageManager = context.packageManager
    private val dataStore = jsonDataStore(context, NAME, PackageChoice.serializer().nullable, null)

    val selection: Flow<PackageChoice?> = dataStore.data

    val selectedPackageChanges: Flow<Unit> =
        packageChanges(context).filter { it == selection.first()?.packageName }.map {}

    suspend fun options(): List<PackageOption> {
        val chosen = selection.first()
        return withContext(Dispatchers.IO) {
            packageManager.packageOptions(
                packageManager.queryIntentServices(Intent(CAR_LAUNCHER_SERVICE_INTERFACE), 0).map {
                    it.serviceInfo.applicationInfo
                },
                chosen,
            )
        }
    }

    suspend fun select(choice: PackageChoice?) {
        externalScope.launch { dataStore.updateData { choice } }.join()
    }

    suspend fun resolve(choice: PackageChoice): ResolveResult =
        withContext(Dispatchers.IO) {
            try {
                ResolveResult.Success(launcher(choice))
            } catch (e: UnusableLauncherException) {
                Log.w(TAG, "Can't use ${choice.packageName} as the car launcher: ${e.message}")
                ResolveResult.Error(e.error)
            }
        }

    private fun launcher(choice: PackageChoice): CarLauncher {
        val packageName = choice.packageName
        val application =
            try {
                packageManager.getApplicationInfo(packageName, 0)
            } catch (_: PackageManager.NameNotFoundException) {
                throw UnusableLauncherException(CarLauncherError.NOT_INSTALLED, "Not installed")
            }
        if (!packageManager.isSignedWith(packageName, choice.signer)) {
            throw UnusableLauncherException(
                CarLauncherError.SIGNED_WITH_ANOTHER_KEY,
                "Signed with another key",
            )
        }
        val service =
            packageManager
                .queryIntentServices(
                    Intent(CAR_LAUNCHER_SERVICE_INTERFACE).setPackage(packageName),
                    PackageManager.GET_META_DATA,
                )
                .firstOrNull()
                ?.serviceInfo ?: invalid("No $CAR_LAUNCHER_SERVICE_INTERFACE service")
        val homeName =
            service.metaData?.getString(CAR_HOME_ACTIVITY_META_DATA)
                ?: invalid("${service.name} has no $CAR_HOME_ACTIVITY_META_DATA meta-data")
        val home =
            activity(ComponentName(packageName, className(packageName, homeName)))
                ?: invalid("No activity $homeName")
        val error =
            carLauncherDeclarationError(
                DeclaredComponent(service.exported, service.permission),
                DeclaredComponent(home.exported, home.permission),
                home.launchMode,
            )
        if (error != null) invalid(error)
        return CarLauncher(
            packageManager.getApplicationLabel(application).toString(),
            ComponentName(packageName, service.name),
            ComponentName(packageName, home.name),
            choice.signer,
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

    private fun invalid(message: String): Nothing =
        throw UnusableLauncherException(CarLauncherError.INVALID, message)
}
