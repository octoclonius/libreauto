package io.github.octoclonius.libreauto.certificateprovider

import android.content.res.Resources
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.octoclonius.libreauto.certificate.MAX_CERTIFICATE_OR_KEY_KIB
import io.github.octoclonius.libreauto.certificateprovider.RefusedFile.Reason
import io.github.octoclonius.libreauto.phone.designsystem.component.PageColumn
import io.github.octoclonius.libreauto.phone.designsystem.component.PageScaffold
import io.github.octoclonius.libreauto.phone.designsystem.component.StatusRow
import kotlinx.coroutines.launch

private const val ANY_TYPE = "*/*"

@Composable
internal fun SettingsScreen() {
    val repository = LocalContext.current.certificateProviderContainer.certificateFilesRepository
    val loaded by repository.files.collectAsStateWithLifecycle(initialValue = null)
    val snackbar = remember { SnackbarHostState() }
    PageScaffold(
        title = stringResource(R.string.app_name),
        onBack = null,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { innerPadding ->
        PageColumn(Modifier.padding(innerPadding)) {
            loaded?.let { files ->
                FileRow(
                    title = stringResource(R.string.certificate),
                    file = files.certificate,
                    choose = repository::chooseCertificate,
                    snackbar = snackbar,
                )
                FileRow(
                    title = stringResource(R.string.private_key),
                    file = files.privateKey,
                    choose = repository::choosePrivateKey,
                    snackbar = snackbar,
                )
            }
        }
    }
}

@Composable
private fun FileRow(
    title: String,
    file: PickedFile?,
    choose: suspend (Uri) -> RefusedFile?,
    snackbar: SnackbarHostState,
) {
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            scope.launch {
                val refused = choose(uri)
                snackbar.currentSnackbarData?.dismiss()
                if (refused != null) {
                    snackbar.showSnackbar(
                        resources.message(refused),
                        duration = SnackbarDuration.Long,
                    )
                }
            }
        }
    StatusRow(
        title = title,
        status = file?.name ?: stringResource(R.string.choose_file),
        onClick = { picker.launch(arrayOf(ANY_TYPE)) },
    )
}

private fun Resources.message(refused: RefusedFile): String =
    when (refused.reason) {
        Reason.Unreadable -> getString(R.string.file_unreadable, refused.name)
        Reason.TooLarge ->
            getString(R.string.file_too_large, refused.name, MAX_CERTIFICATE_OR_KEY_KIB)
        Reason.NotACertificate -> getString(R.string.file_not_a_certificate, refused.name)
        Reason.NotAPrivateKey -> getString(R.string.file_not_a_private_key, refused.name)
        Reason.KeyMismatch -> getString(R.string.file_key_mismatch, refused.name)
    }
