package io.github.octoclonius.libreauto.projection.roles

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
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

abstract class RoleRepository<H : RoleHolder>
internal constructor(
    context: Context,
    name: String,
    private val role: String,
    private val externalScope: CoroutineScope,
) {

    companion object {
        private const val TAG = "RoleRepository"
    }

    private class UnusableException(override val message: String) : Exception(message)

    protected val packageManager: PackageManager = context.packageManager
    private val dataStore = jsonDataStore(context, name, PackageChoice.serializer().nullable, null)
    private val libreAutoSigner by lazy { packageManager.signer(context.packageName) }

    val holder: Flow<H?> =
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

    suspend fun select(choice: PackageChoice) {
        externalScope.launch { dataStore.updateData { choice } }.join()
    }

    internal abstract fun declaringPackages(): List<String>

    internal abstract fun holderFor(choice: PackageChoice): H

    internal fun invalid(message: String): Nothing = throw UnusableException(message)

    private suspend fun forget(selected: PackageChoice) {
        Log.i(TAG, "Forgot the $role ${selected.packageName}: it can't be used anymore")
        dataStore.updateData { saved -> saved.takeUnless { it == selected } }
    }

    private fun holderOrNull(choice: PackageChoice): H? =
        try {
            if (!packageManager.isSignedWith(choice.packageName, choice.signer)) {
                invalid("Not installed, or signed with another key")
            }
            holderFor(choice)
        } catch (e: UnusableException) {
            Log.w(TAG, "Can't use ${choice.packageName} as the $role: ${e.message}")
            null
        }

    private fun defaultHolder(): H? {
        val signer = libreAutoSigner ?: return null
        return declaringPackages()
            .singleOrNull { packageManager.isSignedWith(it, signer) }
            ?.let { holderOrNull(PackageChoice(it, signer)) }
    }
}
