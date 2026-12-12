package io.github.octoclonius.libreauto.phone.designsystem.component

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.octoclonius.libreauto.phone.designsystem.R

@Composable
fun RuntimePermissionRow(
    permission: String,
    title: String,
    summary: String,
    isAllowed: Boolean,
    onResult: () -> Unit,
) {
    val context = LocalContext.current
    val activity = checkNotNull(LocalActivity.current)
    var wasRationaleShown by rememberSaveable { mutableStateOf(false) }
    val request =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted
            ->
            val isRationaleShown = activity.shouldShowRequestPermissionRationale(permission)
            if (isDeniedWithoutDialog(isGranted, wasRationaleShown, isRationaleShown)) {
                context.startActivity(appInfo(context))
            }
            onResult()
        }
    PermissionRow(title, summary, isAllowed) {
        if (isAllowed) {
            context.startActivity(appInfo(context))
        } else {
            wasRationaleShown = activity.shouldShowRequestPermissionRationale(permission)
            request.launch(permission)
        }
    }
}

@Composable
fun PermissionRow(title: String, summary: String, isAllowed: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        modifier = Modifier.clickable(onClick = onClick),
        supportingContent = { Text(summary) },
        trailingContent = {
            Text(
                stringResource(
                    if (isAllowed) R.string.permission_allowed else R.string.permission_not_allowed
                )
            )
        },
    )
}

internal fun isDeniedWithoutDialog(
    isGranted: Boolean,
    wasRationaleShown: Boolean,
    isRationaleShown: Boolean,
): Boolean = !isGranted && !wasRationaleShown && !isRationaleShown

private fun appInfo(context: Context): Intent =
    Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    )
