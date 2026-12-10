package io.github.octoclonius.libreauto.projection.roles

import android.content.Context
import io.github.octoclonius.libreauto.datastore.jsonDataStore
import io.github.octoclonius.libreauto.privileged.api.IPrivilegedService
import io.github.octoclonius.libreauto.projection.CarSessionHolder
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.privileged.call
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.nullable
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

    private val dataStore = jsonDataStore(context, NAME, String.serializer().nullable, null)

    fun start() {
        externalScope.launch(Dispatchers.IO) {
            combine(privileged.service, systemUis.selection, carSessionHolder.session) {
                    service,
                    choice,
                    _ ->
                    service to choice?.packageName
                }
                .collect { (service, chosen) -> if (service != null) follow(service, chosen) }
        }
    }

    private suspend fun follow(service: IPrivilegedService, chosen: String?) {
        val granted = dataStore.data.first()
        if (granted != null && granted != chosen) {
            service.call("reset $granted's access to the phone's calls") {
                it.resetCallAccess(granted)
            }
            save(null)
        }
        if (chosen == null) return
        val isGranted =
            service.call("allow $chosen the phone's calls") { it.allowCallAccess(chosen) }
        if (isGranted == true) save(chosen)
    }

    private suspend fun save(packageName: String?) {
        externalScope.launch { dataStore.updateData { packageName } }.join()
    }
}
