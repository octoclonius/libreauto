package io.github.octoclonius.libreauto.systemui

import android.app.ActivityManager
import android.content.Context

internal fun isInLockTaskMode(context: Context): Boolean =
    context.getSystemService(ActivityManager::class.java).lockTaskModeState !=
        ActivityManager.LOCK_TASK_MODE_NONE
