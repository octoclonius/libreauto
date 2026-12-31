package io.github.octoclonius.libreauto.certificateprovider

import android.app.Application

internal class CertificateProviderApplication :
    Application(), CertificateProviderContainer.Provider {

    override val certificateProviderContainer by lazy { CertificateProviderContainer(this) }
}
