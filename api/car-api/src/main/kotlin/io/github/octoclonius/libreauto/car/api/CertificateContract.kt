package io.github.octoclonius.libreauto.car.api

object CertificateContract {
    const val PROVIDER_INTERFACE = "io.github.octoclonius.libreauto.action.CERTIFICATE_PROVIDER"

    const val METHOD_GET_CERTIFICATE = "getCertificate"

    const val KEY_CERTIFICATE = "certificate"
    const val KEY_PRIVATE_KEY = "private_key"
    const val KEY_ERROR = "error"
}
