package io.github.octoclonius.libreauto.projection.roles

import android.content.Context
import io.github.octoclonius.libreauto.datastore.jsonDataStore
import io.github.octoclonius.libreauto.privileged.api.IPrivilegedService
import io.github.octoclonius.libreauto.projection.CarSessionHolder
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.privileged.call
import io.github.octoclonius.libreauto.projection.trust.PackageChoice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer

class CarSystemUiCallAccess(
    context: Context,
    private val privileged: PrivilegedServiceConnection,
    private val systemUis: CarSystemUiRepository,
    private val carSessionHolder: CarSessionHolder,
    private val externalScope: CoroutineScope,
) {

    private companion object {
        const val NAME = "car_system_ui_call_access"
    }

    private val dataStore =
        jsonDataStore(context, NAME, ListSerializer(String.serializer()), emptyList())

    fun start() {
        externalScope.launch(Dispatchers.IO) {
            combine(
                    privileged.service,
                    systemUis.choice.distinctUntilChanged(),
                    carSessionHolder.session,
                ) { service, choice, _ ->
                    service to choice
                }
                .collect { (service, choice) -> if (service != null) follow(service, choice) }
        }
    }

    private suspend fun follow(service: IPrivilegedService, choice: PackageChoice?) {
        val chosen = choice?.let { systemUis.resolveOrNull(it) }?.service?.packageName
        val granted = dataStore.data.first()
        val kept = granted.filter { it == chosen || !reset(service, it) }.toMutableList()
        if (chosen != null) {
            val isGranted =
                service.call("allow $chosen the phone's calls") { it.allowCallAccess(chosen) }
            if (isGranted == true && chosen !in kept) kept += chosen
        }
        if (kept != granted) save(kept)
    }

    private fun reset(service: IPrivilegedService, packageName: String): Boolean =
        service.call("reset $packageName's access to the phone's calls") {
            it.resetCallAccess(packageName)
        } != null

    private suspend fun save(packageNames: List<String>) {
        externalScope.launch { dataStore.updateData { packageNames } }.join()
    }
}
