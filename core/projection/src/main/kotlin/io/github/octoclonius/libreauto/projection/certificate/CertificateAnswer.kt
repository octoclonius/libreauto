package io.github.octoclonius.libreauto.projection.certificate

import io.github.octoclonius.libreauto.certificate.MAX_CERTIFICATE_OR_KEY_BYTES
import io.github.octoclonius.libreauto.certificate.belongsTo
import io.github.octoclonius.libreauto.certificate.parseCertificate
import io.github.octoclonius.libreauto.certificate.parsePrivateKey
import io.github.octoclonius.libreauto.projection.certificate.CertificateRepository.FetchResult
import io.github.octoclonius.libreauto.projection.describe

internal const val MAX_PROVIDER_ERROR_CHARS = 256

internal fun checkAnswer(error: String?, certBytes: ByteArray?, keyBytes: ByteArray?): FetchResult {
    if (error != null) {
        return FetchResult.Error(CertificateError.Other(error.take(MAX_PROVIDER_ERROR_CHARS)))
    }
    if (certBytes == null || keyBytes == null) {
        return FetchResult.Error(CertificateError.NoCertificate)
    }
    if (maxOf(certBytes.size, keyBytes.size) > MAX_CERTIFICATE_OR_KEY_BYTES) {
        return FetchResult.Error(CertificateError.AnswerTooLarge)
    }
    return try {
        val certificate = parseCertificate(certBytes)
        val key = parsePrivateKey(keyBytes)
        if (key.belongsTo(certificate)) FetchResult.Success(certificate, key)
        else FetchResult.Error(CertificateError.KeyMismatch)
    } catch (e: Exception) {
        FetchResult.Error(CertificateError.Other(describe(e)))
    }
}
