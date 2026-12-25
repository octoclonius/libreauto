package io.github.octoclonius.libreauto.projection.certificate

import android.content.Context
import android.content.Intent
import android.os.Bundle
import io.github.octoclonius.libreauto.datastore.jsonDataStore
import io.github.octoclonius.libreauto.projection.describe
import io.github.octoclonius.libreauto.projection.trust.PackageChoice
import io.github.octoclonius.libreauto.projection.trust.PackageOption
import io.github.octoclonius.libreauto.projection.trust.isSignedWith
import io.github.octoclonius.libreauto.projection.trust.packageOptions
import java.security.PrivateKey
import java.security.cert.X509Certificate
import java.util.concurrent.ExecutionException
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.nullable

class CertificateRepository(
    private val context: Context,
    private val externalScope: CoroutineScope,
) {

    companion object {
        const val ACTION = "io.github.octoclonius.libreauto.action.CERTIFICATE_PROVIDER"
        const val METHOD_GET_CERTIFICATE = "getCertificate"

        const val KEY_CERT = "cert"
        const val KEY_KEY = "key"
        const val KEY_ERROR = "error"

        private const val CALL_TIMEOUT_MILLIS = 5_000L

        private const val NAME = "certificate_provider"
    }

    sealed interface FetchResult {
        class Success(val certificate: X509Certificate, val key: PrivateKey) : FetchResult

        class Error(val error: CertificateError) : FetchResult
    }

    private class UnavailableException(val error: CertificateError) : Exception()

    private val packageManager = context.packageManager
    private val dataStore = jsonDataStore(context, NAME, PackageChoice.serializer().nullable, null)

    val choice: Flow<PackageChoice?> = dataStore.data

    suspend fun options(): List<PackageOption> {
        val chosen = choice.first()
        return withContext(Dispatchers.IO) {
            packageManager.packageOptions(
                packageManager.queryIntentContentProviders(Intent(ACTION), 0).map {
                    it.providerInfo.applicationInfo
                },
                chosen,
            )
        }
    }

    suspend fun select(choice: PackageChoice?) {
        externalScope.launch { dataStore.updateData { choice } }.join()
    }

    suspend fun fetch(choice: PackageChoice): FetchResult =
        withContext(Dispatchers.IO) {
            try {
                request(choice)
            } catch (e: UnavailableException) {
                FetchResult.Error(e.error)
            }
        }

    private fun request(choice: PackageChoice): FetchResult {
        val packageName = choice.packageName
        val authority = authority(packageName) ?: unavailable(CertificateError.NotAProvider)
        if (!packageManager.isSignedWith(packageName, choice.signer)) {
            unavailable(CertificateError.SignedWithAnotherKey)
        }
        val reply = call(authority)
        val (error, certBytes, keyBytes) =
            try {
                Triple(
                    reply.getString(KEY_ERROR),
                    reply.getByteArray(KEY_CERT),
                    reply.getByteArray(KEY_KEY),
                )
            } catch (e: RuntimeException) {
                unavailable(CertificateError.Other(describe(e)))
            }
        return checkAnswer(error, certBytes, keyBytes)
    }

    private fun call(authority: String): Bundle {
        val client =
            try {
                context.contentResolver.acquireUnstableContentProviderClient(authority)
            } catch (e: SecurityException) {
                unavailable(CertificateError.Other(describe(e)))
            } ?: unavailable(CertificateError.Unreachable)
        try {
            val call = FutureTask { client.call(METHOD_GET_CERTIFICATE, null, null) }
            Thread(call, "certificate-provider").apply { isDaemon = true }.start()
            return try {
                call.get(CALL_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
            } catch (_: TimeoutException) {
                unavailable(CertificateError.TimedOut)
            } catch (e: ExecutionException) {
                unavailable(CertificateError.Other(describe(e.cause ?: e)))
            } ?: unavailable(CertificateError.NoAnswer)
        } finally {
            client.close()
        }
    }

    private fun authority(packageName: String): String? =
        packageManager
            .queryIntentContentProviders(Intent(ACTION).setPackage(packageName), 0)
            .firstOrNull()
            ?.providerInfo
            ?.authority
            ?.substringBefore(';')

    private fun unavailable(error: CertificateError): Nothing = throw UnavailableException(error)
}
