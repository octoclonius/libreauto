package io.github.octoclonius.libreauto.projection.certificate

sealed interface CertificateError {
    data object NotAProvider : CertificateError

    data object SignedWithAnotherKey : CertificateError

    data object Unprotected : CertificateError

    data object Unreachable : CertificateError

    data object TimedOut : CertificateError

    data object NoAnswer : CertificateError

    data object NoCertificate : CertificateError

    data object AnswerTooLarge : CertificateError

    data object KeyMismatch : CertificateError

    data class Other(val message: String) : CertificateError
}
