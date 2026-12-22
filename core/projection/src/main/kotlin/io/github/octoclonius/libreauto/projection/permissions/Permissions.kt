package io.github.octoclonius.libreauto.projection.permissions

import android.content.Context
import android.content.pm.PackageManager

internal fun Context.isGranted(permission: String): Boolean =
    checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
