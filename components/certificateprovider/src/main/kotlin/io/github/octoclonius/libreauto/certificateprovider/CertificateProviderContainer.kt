package io.github.octoclonius.libreauto.certificateprovider

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

internal class CertificateProviderContainer(context: Context) {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val certificateFilesRepository = CertificateFilesRepository(context, applicationScope)

    interface Provider {
        val certificateProviderContainer: CertificateProviderContainer
    }
}

internal val Context.certificateProviderContainer: CertificateProviderContainer
    get() =
        (applicationContext as CertificateProviderContainer.Provider).certificateProviderContainer
