package io.github.octoclonius.libreauto.car.component

import java.security.PrivateKey
import java.security.cert.X509Certificate

/** Result of a [CarCertificateProvider.onGetCertificate] call. */
public sealed interface CertificateResult {

    /**
     * Success result object for [CarCertificateProvider.onGetCertificate].
     *
     * @throws IllegalArgumentException if [privateKey] does not support encoding
     */
    public class Success(
        /** Certificate to present to the car. */
        public val certificate: X509Certificate,
        /**
         * RSA private key of the [certificate]. Keys from the Android Keystore system are not
         * supported.
         */
        public val privateKey: PrivateKey,
    ) : CertificateResult {
        init {
            requireNotNull(privateKey.encoded) { "The private key can't leave this app" }
        }
    }

    /**
     * Error result object for [CarCertificateProvider.onGetCertificate].
     *
     * This return type indicates an expected, recoverable error (such as a missing certificate).
     */
    public class Error(
        /** Message to display to the user. */
        public val message: String
    ) : CertificateResult
}
