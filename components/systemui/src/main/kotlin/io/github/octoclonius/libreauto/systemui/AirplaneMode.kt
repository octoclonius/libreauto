package io.github.octoclonius.libreauto.systemui

import android.content.Context
import android.provider.Settings

internal fun isAirplaneModeOn(context: Context): Boolean =
    Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
