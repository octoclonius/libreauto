package io.github.octoclonius.libreauto.projection.certificate

import android.content.Context
import android.content.Intent
import android.content.pm.ProviderInfo
import android.os.Bundle
import io.github.octoclonius.libreauto.car.api.CarCertificateContract.GET_CERTIFICATE_PERMISSION
import io.github.octoclonius.libreauto.car.api.CarCertificateContract.KEY_CERTIFICATE
import io.github.octoclonius.libreauto.car.api.CarCertificateContract.KEY_ERROR
import io.github.octoclonius.libreauto.car.api.CarCertificateContract.KEY_PRIVATE_KEY
import io.github.octoclonius.libreauto.car.api.CarCertificateContract.METHOD_GET_CERTIFICATE
import io.github.octoclonius.libreauto.car.api.CarCertificateContract.PROVIDER_INTERFACE
import io.github.octoclonius.libreauto.projection.describe
import io.github.octoclonius.libreauto.projection.roles.RoleRepository
import io.github.octoclonius.libreauto.projection.trust.PackageChoice
import io.github.octoclonius.libreauto.projection.trust.settingsActivity
import java.security.PrivateKey
import java.security.cert.X509Certificate
import java.util.concurrent.ExecutionException
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class CertificateRepository(private val context: Context, externalScope: CoroutineScope) :
    RoleRepository<CertificateProvider>(
        context,
        name = "certificate_provider",
        role = "certificate provider",
        externalScope,
    ) {

    companion object {
        private const val CALL_TIMEOUT_MILLIS = 5_000L
    }

    sealed interface FetchResult {
        class Success(val certificate: X509Certificate, val key: PrivateKey) : FetchResult

        class Error(val error: CertificateError) : FetchResult
    }

    private class UnavailableException(val error: CertificateError) : Exception()

    suspend fun fetch(provider: CertificateProvider): FetchResult =
        withContext(Dispatchers.IO) {
            try {
                request(provider)
            } catch (e: UnavailableException) {
                FetchResult.Error(e.error)
            }
        }

    override fun declaringPackages(): List<String> =
        providers(packageName = null).map { it.packageName }.distinct()

    override fun holderFor(choice: PackageChoice): CertificateProvider {
        val provider =
            providers(choice.packageName).firstOrNull()
                ?: invalid("No $PROVIDER_INTERFACE content provider")
        if (
            provider.readPermission != GET_CERTIFICATE_PERMISSION ||
                provider.writePermission != GET_CERTIFICATE_PERMISSION
        ) {
            invalid("Its content provider doesn't require $GET_CERTIFICATE_PERMISSION")
        }
        return CertificateProvider(
            choice,
            packageManager.getApplicationLabel(provider.applicationInfo).toString(),
            packageManager.settingsActivity(choice.packageName),
            provider.authority.substringBefore(';'),
        )
    }

    private fun request(provider: CertificateProvider): FetchResult {
        val reply = call(provider.authority)
        val (error, certBytes, keyBytes) =
            try {
                Triple(
                    reply.getString(KEY_ERROR),
                    reply.getByteArray(KEY_CERTIFICATE),
                    reply.getByteArray(KEY_PRIVATE_KEY),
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

    private fun providers(packageName: String?): List<ProviderInfo> =
        packageManager
            .queryIntentContentProviders(Intent(PROVIDER_INTERFACE).setPackage(packageName), 0)
            .map { it.providerInfo }

    private fun unavailable(error: CertificateError): Nothing = throw UnavailableException(error)
}
