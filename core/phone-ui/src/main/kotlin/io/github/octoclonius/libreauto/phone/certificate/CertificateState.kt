package io.github.octoclonius.libreauto.phone.certificate

import java.time.Instant

internal sealed interface CertificateState {
    data object Loading : CertificateState

    data object NotSelected : CertificateState

    data object Pending : CertificateState

    data class Success(val notBefore: Instant, val notAfter: Instant) : CertificateState

    data class Error(val message: String) : CertificateState
}
