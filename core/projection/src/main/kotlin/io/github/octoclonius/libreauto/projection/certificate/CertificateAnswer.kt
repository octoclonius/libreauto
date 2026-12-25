package io.github.octoclonius.libreauto.projection.certificate

import io.github.octoclonius.libreauto.projection.certificate.CertificateRepository.FetchResult
import io.github.octoclonius.libreauto.projection.describe
import java.io.ByteArrayInputStream
import java.security.KeyFactory
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec

internal const val MAX_CERTIFICATE_OR_KEY_BYTES = 16 * 1024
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
    val certificate =
        try {
            CertificateFactory.getInstance("X.509")
                .generateCertificate(ByteArrayInputStream(certBytes)) as X509Certificate
        } catch (e: Exception) {
            return FetchResult.Error(CertificateError.Other(describe(e)))
        }
    val key =
        try {
            KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(keyBytes))
                as RSAPrivateKey
        } catch (e: Exception) {
            return FetchResult.Error(CertificateError.Other(describe(e)))
        }
    if ((certificate.publicKey as? RSAPublicKey)?.modulus != key.modulus) {
        return FetchResult.Error(CertificateError.KeyMismatch)
    }
    return FetchResult.Success(certificate, key)
}
