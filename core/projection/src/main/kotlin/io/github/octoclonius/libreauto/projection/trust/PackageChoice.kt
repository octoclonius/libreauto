package io.github.octoclonius.libreauto.projection.trust

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import java.security.MessageDigest
import kotlinx.serialization.Serializable

@Serializable
class PackageChoice(val packageName: String, val signer: ByteArray) {
    override fun equals(other: Any?): Boolean =
        other is PackageChoice &&
            packageName == other.packageName &&
            signer.contentEquals(other.signer)

    override fun hashCode(): Int = 31 * packageName.hashCode() + signer.contentHashCode()
}

class PackageOption(val name: String, val choice: PackageChoice, val isSelected: Boolean)

internal fun PackageManager.packageOptions(
    applications: List<ApplicationInfo>,
    chosen: PackageChoice?,
): List<PackageOption> =
    applications
        .distinctBy { it.packageName }
        .mapNotNull { info ->
            signer(info.packageName)?.let { signer ->
                PackageOption(
                    getApplicationLabel(info).toString(),
                    PackageChoice(info.packageName, signer),
                    isSelected =
                        chosen != null &&
                            chosen.packageName == info.packageName &&
                            isSignedWith(info.packageName, chosen.signer),
                )
            }
        }
        .sortedBy { it.name }

internal fun PackageManager.signer(packageName: String): ByteArray? {
    val signing =
        try {
            getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo
        } catch (_: PackageManager.NameNotFoundException) {
            null
        } ?: return null
    if (signing.hasMultipleSigners()) return null
    return signing.signingCertificateHistory.lastOrNull()?.let {
        MessageDigest.getInstance("SHA-256").digest(it.toByteArray())
    }
}

internal fun PackageManager.isInstalled(packageName: String): Boolean =
    try {
        getApplicationInfo(packageName, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

internal fun PackageManager.isSignedWith(packageName: String, signer: ByteArray): Boolean =
    hasSigningCertificate(packageName, signer, PackageManager.CERT_INPUT_SHA256)
