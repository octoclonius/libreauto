package io.github.octoclonius.libreauto.certificateprovider

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import io.github.octoclonius.libreauto.car.api.CertificateContract.KEY_CERTIFICATE
import io.github.octoclonius.libreauto.car.api.CertificateContract.KEY_ERROR
import io.github.octoclonius.libreauto.car.api.CertificateContract.KEY_PRIVATE_KEY
import io.github.octoclonius.libreauto.car.api.CertificateContract.METHOD_GET_CERTIFICATE
import io.github.octoclonius.libreauto.car.api.LIBREAUTO_PACKAGE
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

internal class CertificateProvider : ContentProvider() {

    override fun onCreate() = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        val caller = callingPackage
        if (caller != LIBREAUTO_PACKAGE) {
            throw SecurityException("$caller may not ask for the certificate")
        }
        if (method != METHOD_GET_CERTIFICATE) return null
        val context = requireContext()
        val repository = context.certificateProviderContainer.certificateFilesRepository
        val (certificate, privateKey) = runBlocking { repository.files.first() }
        return Bundle().apply {
            if (certificate == null || privateKey == null) {
                putString(KEY_ERROR, context.getString(R.string.nothing_chosen))
            } else {
                putByteArray(KEY_CERTIFICATE, certificate.bytes)
                putByteArray(KEY_PRIVATE_KEY, privateKey.bytes)
            }
        }
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ) = 0
}
