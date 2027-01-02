package io.github.octoclonius.libreauto.car.component

import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import androidx.annotation.WorkerThread
import io.github.octoclonius.libreauto.car.api.CarCertificateContract
import io.github.octoclonius.libreauto.car.api.LIBREAUTO_PACKAGE

/**
 * Base class for a provider of the certificate that LibreAuto uses to authenticate with cars.
 *
 * Manifest requirements:
 * - The manifest declaration of this provider must include `android:exported="true"` and an intent
 *   filter for [PROVIDER_INTERFACE]. It must also include
 *   `android:permission="io.github.octoclonius.libreauto.permission.GET_CERTIFICATE"` to ensure
 *   that only LibreAuto can access it.
 * - The app can include an exported activity with an intent filter for
 *   [Intent.ACTION_APPLICATION_PREFERENCES] to show a settings button for the provider in
 *   LibreAuto. This activity must not require a permission.
 *
 * For example:
 * ```
 * <provider
 *     android:name=".MyCarCertificateProvider"
 *     android:authorities="com.example.mycarcertificateprovider"
 *     android:exported="true"
 *     android:permission="io.github.octoclonius.libreauto.permission.GET_CERTIFICATE">
 *     <intent-filter>
 *         <action android:name="io.github.octoclonius.libreauto.car.component.CarCertificateProvider" />
 *     </intent-filter>
 * </provider>
 * ```
 */
public abstract class CarCertificateProvider : ContentProvider() {

    public companion object {
        /**
         * The intent action used to find the provider. [CarCertificateProvider] must declare an
         * intent filter for this action in the manifest.
         */
        public const val PROVIDER_INTERFACE: String = CarCertificateContract.PROVIDER_INTERFACE
    }

    /**
     * Called when LibreAuto requests the certificate, for example, when a car connects.
     *
     * This can be called from multiple threads, and before [Application.onCreate]. The request
     * times out after 5 seconds.
     *
     * @return the certificate and its private key, or an error
     */
    @WorkerThread public abstract fun onGetCertificate(): CertificateResult

    override fun attachInfo(context: Context, info: ProviderInfo) {
        val permission = CarCertificateContract.GET_CERTIFICATE_PERMISSION
        if (!info.exported) throw SecurityException("The certificate provider must be exported")
        if (info.readPermission != permission || info.writePermission != permission) {
            throw SecurityException("The certificate provider must require $permission")
        }
        super.attachInfo(context, info)
    }

    override fun onCreate(): Boolean = true

    final override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        if (callingPackage != LIBREAUTO_PACKAGE) {
            throw SecurityException("$callingPackage may not ask for the certificate")
        }
        if (method != CarCertificateContract.METHOD_GET_CERTIFICATE) return null
        return Bundle().apply {
            when (val result = onGetCertificate()) {
                is CertificateResult.Success -> {
                    putByteArray(
                        CarCertificateContract.KEY_CERTIFICATE,
                        result.certificate.encoded,
                    )
                    putByteArray(CarCertificateContract.KEY_PRIVATE_KEY, result.privateKey.encoded)
                }
                is CertificateResult.Error ->
                    putString(CarCertificateContract.KEY_ERROR, result.message)
            }
        }
    }

    final override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    final override fun getType(uri: Uri): String? = null

    final override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    final override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    final override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0
}
