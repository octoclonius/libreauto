package io.github.octoclonius.libreauto.projection.calls

import android.content.Context
import io.github.octoclonius.libreauto.datastore.jsonDataStore
import io.github.octoclonius.libreauto.privileged.api.IPrivilegedService
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.privileged.call
import io.github.octoclonius.libreauto.projection.roles.CarSystemUiRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer

internal class CallAccess(
    context: Context,
    private val privileged: PrivilegedServiceConnection,
    private val systemUis: CarSystemUiRepository,
    private val externalScope: CoroutineScope,
) {

    companion object {
        private const val NAME = "car_system_ui_call_access"
    }

    private val appPackage = context.packageName
    private val dataStore =
        jsonDataStore(context, NAME, ListSerializer(String.serializer()), emptyList())

    fun start() {
        externalScope.launch(Dispatchers.IO) {
            privileged.whileRunning("call access changes") { service ->
                allow(service, appPackage)
                systemUis.holder.collect { follow(service, it?.component?.service?.packageName) }
            }
        }
    }

    private suspend fun follow(service: IPrivilegedService, chosen: String?) {
        val granted = dataStore.data.first()
        val kept = granted.filter { it == chosen || !reset(service, it) }.toMutableList()
        if (chosen != null && allow(service, chosen) && chosen !in kept) kept += chosen
        if (kept != granted) save(kept)
    }

    private fun allow(service: IPrivilegedService, packageName: String): Boolean =
        service.call("allow $packageName the phone's calls") { it.allowCallAccess(packageName) } ==
            true

    private fun reset(service: IPrivilegedService, packageName: String): Boolean =
        service.call("reset $packageName's access to the phone's calls") {
            it.resetCallAccess(packageName)
        } != null

    private suspend fun save(packageNames: List<String>) {
        externalScope.launch { dataStore.updateData { packageNames } }.join()
    }
}
