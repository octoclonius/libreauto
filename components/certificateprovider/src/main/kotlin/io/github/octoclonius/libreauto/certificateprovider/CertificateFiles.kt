package io.github.octoclonius.libreauto.certificateprovider

import kotlinx.serialization.Serializable

@Serializable
internal data class CertificateFiles(
    val certificate: PickedFile? = null,
    val privateKey: PickedFile? = null,
)

@Serializable internal class PickedFile(val name: String, val bytes: ByteArray)
