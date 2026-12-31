package io.github.octoclonius.libreauto.projection.trust

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager

internal fun PackageManager.settingsActivity(packageName: String): ComponentName? =
    queryIntentActivities(
            Intent(Intent.ACTION_APPLICATION_PREFERENCES).setPackage(packageName),
            0,
        )
        .firstOrNull { it.activityInfo.exported && it.activityInfo.permission == null }
        ?.activityInfo
        ?.let { ComponentName(it.packageName, it.name) }
