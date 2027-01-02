package io.github.octoclonius.libreauto.certificateprovider

import io.github.octoclonius.libreauto.car.component.CarCertificateProvider
import io.github.octoclonius.libreauto.car.component.CertificateResult
import io.github.octoclonius.libreauto.certificate.parseCertificate
import io.github.octoclonius.libreauto.certificate.parsePrivateKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

internal class CertificateProvider : CarCertificateProvider() {

    override fun onGetCertificate(): CertificateResult {
        val context = requireContext()
        val repository = context.certificateProviderContainer.certificateFilesRepository
        val (certificate, privateKey) = runBlocking { repository.files.first() }
        return if (certificate == null || privateKey == null) {
            CertificateResult.Error(context.getString(R.string.nothing_chosen))
        } else {
            CertificateResult.Success(
                parseCertificate(certificate.bytes),
                parsePrivateKey(privateKey.bytes),
            )
        }
    }
}
