package io.github.octoclonius.libreauto.phone.trust

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.github.octoclonius.libreauto.phone.R

private const val TAG = "SettingsButton"

@Composable
internal fun SettingsButton(settings: ComponentName) {
    val context = LocalContext.current
    IconButton(onClick = { context.startSettings(settings) }) {
        Icon(
            painterResource(R.drawable.ic_settings),
            contentDescription = stringResource(R.string.settings_title),
        )
    }
}

private fun Context.startSettings(settings: ComponentName) {
    try {
        startActivity(Intent(Intent.ACTION_APPLICATION_PREFERENCES).setComponent(settings))
    } catch (e: RuntimeException) {
        if (e !is ActivityNotFoundException && e !is SecurityException) throw e
        Log.w(TAG, "Can't open the settings of $settings", e)
    }
}
