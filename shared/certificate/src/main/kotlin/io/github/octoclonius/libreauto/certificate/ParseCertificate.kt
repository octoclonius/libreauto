package io.github.octoclonius.libreauto.certificate

import java.io.ByteArrayInputStream
import java.security.KeyFactory
import java.security.cert.CertificateException
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.PKCS8EncodedKeySpec

const val MAX_CERTIFICATE_OR_KEY_KIB = 16
const val MAX_CERTIFICATE_OR_KEY_BYTES = MAX_CERTIFICATE_OR_KEY_KIB * 1024

fun parseCertificate(bytes: ByteArray): X509Certificate =
    CertificateFactory.getInstance("X.509").generateCertificate(ByteArrayInputStream(bytes))
        as X509Certificate? ?: throw CertificateException("No certificate")

fun parsePrivateKey(bytes: ByteArray): RSAPrivateKey =
    KeyFactory.getInstance("RSA").generatePrivate(PKCS8EncodedKeySpec(bytes)) as RSAPrivateKey

fun RSAPrivateKey.belongsTo(certificate: X509Certificate): Boolean =
    (certificate.publicKey as? RSAPublicKey)?.modulus == modulus
