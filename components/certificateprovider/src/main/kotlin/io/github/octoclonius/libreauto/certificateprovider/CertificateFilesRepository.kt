package io.github.octoclonius.libreauto.certificateprovider

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import io.github.octoclonius.libreauto.certificate.MAX_CERTIFICATE_OR_KEY_BYTES
import io.github.octoclonius.libreauto.certificate.belongsTo
import io.github.octoclonius.libreauto.certificate.parseCertificate
import io.github.octoclonius.libreauto.certificate.parsePrivateKey
import io.github.octoclonius.libreauto.certificateprovider.RefusedFile.Reason
import io.github.octoclonius.libreauto.datastore.jsonDataStore
import java.io.IOException
import java.security.GeneralSecurityException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class CertificateFilesRepository(
    context: Context,
    private val externalScope: CoroutineScope,
) {

    companion object {
        private const val TAG = "CertificateFilesRepository"
        private const val NAME = "certificate_files"
    }

    private class RefusedException(val reason: Reason) : Exception()

    private val resolver = context.contentResolver
    private val dataStore =
        jsonDataStore(context, NAME, CertificateFiles.serializer(), CertificateFiles())

    val files: Flow<CertificateFiles> = dataStore.data

    suspend fun chooseCertificate(uri: Uri): RefusedFile? =
        choose(uri) { file ->
            val certificate = parse(Reason.NotACertificate) { parseCertificate(file.bytes) }
            save { files ->
                CertificateFiles(
                    certificate = file,
                    privateKey =
                        files.privateKey?.takeIf {
                            parsePrivateKey(it.bytes).belongsTo(certificate)
                        },
                )
            }
        }

    suspend fun choosePrivateKey(uri: Uri): RefusedFile? =
        choose(uri) { file ->
            val key = parse(Reason.NotAPrivateKey) { parsePrivateKey(file.bytes) }
            val certificate = files.first().certificate?.let { parseCertificate(it.bytes) }
            if (certificate != null && !key.belongsTo(certificate)) refuse(Reason.KeyMismatch)
            save { files -> files.copy(privateKey = file) }
        }

    private suspend fun choose(uri: Uri, accept: suspend (PickedFile) -> Unit): RefusedFile? =
        withContext(Dispatchers.IO) {
            val name = read(uri) { displayName(uri) } ?: uri.lastPathSegment.orEmpty()
            try {
                val bytes = read(uri) { bytes(uri) } ?: refuse(Reason.Unreadable)
                if (bytes.size > MAX_CERTIFICATE_OR_KEY_BYTES) refuse(Reason.TooLarge)
                accept(PickedFile(name, bytes))
                null
            } catch (e: RefusedException) {
                RefusedFile(name, e.reason)
            }
        }

    private suspend fun save(change: (CertificateFiles) -> CertificateFiles) {
        externalScope.launch { dataStore.updateData { change(it) } }.join()
    }

    private fun <T> parse(refusal: Reason, block: () -> T): T =
        try {
            block()
        } catch (e: GeneralSecurityException) {
            Log.w(TAG, "The chosen file has the wrong format", e)
            refuse(refusal)
        }

    private fun <T> read(uri: Uri, block: () -> T?): T? =
        try {
            block()
        } catch (e: IOException) {
            Log.w(TAG, "Can't read $uri", e)
            null
        } catch (e: RuntimeException) {
            Log.w(TAG, "The app behind $uri refused", e)
            null
        }

    private fun displayName(uri: Uri): String? =
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }

    private fun bytes(uri: Uri): ByteArray? =
        resolver.openInputStream(uri)?.use { it.readNBytes(MAX_CERTIFICATE_OR_KEY_BYTES + 1) }

    private fun refuse(reason: Reason): Nothing = throw RefusedException(reason)
}
