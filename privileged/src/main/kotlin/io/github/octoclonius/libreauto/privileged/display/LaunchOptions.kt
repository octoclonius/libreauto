package io.github.octoclonius.libreauto.privileged.display

import android.app.ActivityOptions
import android.content.Context

internal fun unanimatedLaunchOptions(context: Context, displayId: Int): ActivityOptions {
    val options = ActivityOptions.makeCustomAnimation(context, 0, 0).setLaunchDisplayId(displayId)
    ActivityOptions::class
        .java
        .getMethod("setOverrideTaskTransition", Boolean::class.javaPrimitiveType)
        .invoke(options, true)
    return options
}
