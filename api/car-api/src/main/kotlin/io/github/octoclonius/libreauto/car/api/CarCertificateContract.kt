package io.github.octoclonius.libreauto.car.api

object CarCertificateContract {
    const val PROVIDER_INTERFACE =
        "io.github.octoclonius.libreauto.car.component.CarCertificateProvider"
    const val GET_CERTIFICATE_PERMISSION =
        "io.github.octoclonius.libreauto.permission.GET_CERTIFICATE"

    const val METHOD_GET_CERTIFICATE = "getCertificate"

    const val KEY_CERTIFICATE = "certificate"
    const val KEY_PRIVATE_KEY = "private_key"
    const val KEY_ERROR = "error"
}
