package io.github.octoclonius.libreauto.projection.certificate

import io.github.octoclonius.libreauto.certificate.MAX_CERTIFICATE_OR_KEY_BYTES
import io.github.octoclonius.libreauto.projection.certificate.CertificateRepository.FetchResult
import io.github.octoclonius.libreauto.protocol.testFile
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Test

class CertificateAnswerTest {

    @Test
    fun aCertificateWithItsKeyIsAccepted() {
        val certificate = testFile("phone.crt")
        val key = testFile("phone.key")
        val result = checkAnswer(null, certificate, key)
        val success = assertInstanceOf(FetchResult.Success::class.java, result)
        assertArrayEquals(certificate, success.certificate.encoded)
        assertArrayEquals(key, success.key.encoded)
    }

    @Test
    fun theProvidersErrorIsShownEvenWithACertificate() {
        val result = checkAnswer("Not set up yet", testFile("phone.crt"), testFile("phone.key"))
        assertEquals(CertificateError.Other("Not set up yet"), error(result))
    }

    @Test
    fun longErrorsAreCut() {
        assertEquals(
            CertificateError.Other("x".repeat(MAX_PROVIDER_ERROR_CHARS)),
            error(checkAnswer("x".repeat(MAX_PROVIDER_ERROR_CHARS + 1), null, null)),
        )
    }

    @Test
    fun aMissingCertificateOrKeyIsRefused() {
        val missing = CertificateError.NoCertificate
        assertEquals(missing, error(checkAnswer(null, null, testFile("phone.key"))))
        assertEquals(missing, error(checkAnswer(null, testFile("phone.crt"), null)))
    }

    @Test
    fun answersOverTheLimitAreRefused() {
        val tooLarge = CertificateError.AnswerTooLarge
        val over = ByteArray(MAX_CERTIFICATE_OR_KEY_BYTES + 1)
        assertEquals(tooLarge, error(checkAnswer(null, over, testFile("phone.key"))))
        assertEquals(tooLarge, error(checkAnswer(null, testFile("phone.crt"), over)))
    }

    @Test
    fun answersAtTheLimitAreRead() {
        assertInstanceOf(
            CertificateError.Other::class.java,
            error(
                checkAnswer(null, ByteArray(MAX_CERTIFICATE_OR_KEY_BYTES), testFile("phone.key"))
            ),
        )
    }

    @Test
    fun aCertificateThatIsNotX509IsRefused() {
        assertInstanceOf(
            CertificateError.Other::class.java,
            error(checkAnswer(null, testFile("phone.key"), testFile("phone.key"))),
        )
    }

    @Test
    fun aKeyThatIsNotPkcs8IsRefused() {
        assertInstanceOf(
            CertificateError.Other::class.java,
            error(checkAnswer(null, testFile("phone.crt"), testFile("phone.crt"))),
        )
    }

    @Test
    fun anotherCertificatesKeyIsRefused() {
        val result = checkAnswer(null, testFile("phone.crt"), testFile("ca.key"))
        assertEquals(CertificateError.KeyMismatch, error(result))
    }

    @Test
    fun anEcKeyIsRefused() {
        assertInstanceOf(
            CertificateError.Other::class.java,
            error(checkAnswer(null, testFile("ec.crt"), testFile("ec.key"))),
        )
    }

    @Test
    fun anEcCertificateIsRefused() {
        val result = checkAnswer(null, testFile("ec.crt"), testFile("phone.key"))
        assertEquals(CertificateError.KeyMismatch, error(result))
    }

    private fun error(result: FetchResult): CertificateError =
        assertInstanceOf(FetchResult.Error::class.java, result).error
}
