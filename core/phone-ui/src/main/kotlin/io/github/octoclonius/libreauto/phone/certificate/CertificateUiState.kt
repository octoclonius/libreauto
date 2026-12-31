package io.github.octoclonius.libreauto.phone.certificate

import android.content.ComponentName

internal data class CertificateUiState(
    val state: CertificateState = CertificateState.Loading,
    val settings: ComponentName? = null,
)
