package io.github.octoclonius.libreauto.phone.certificate

import io.github.octoclonius.libreauto.projection.certificate.CertificateError
import java.time.Instant

internal sealed interface CertificateState {
    data object Loading : CertificateState

    data object NotSelected : CertificateState

    data object Pending : CertificateState

    data class Success(val notBefore: Instant, val notAfter: Instant) : CertificateState

    data class Error(val error: CertificateError) : CertificateState
}
