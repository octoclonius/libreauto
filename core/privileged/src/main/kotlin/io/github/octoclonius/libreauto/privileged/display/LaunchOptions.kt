package io.github.octoclonius.libreauto.privileged.display

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context

internal fun unanimatedLaunchOptions(context: Context, displayId: Int): ActivityOptions {
    val options = ActivityOptions.makeCustomAnimation(context, 0, 0).setLaunchDisplayId(displayId)
    ActivityOptions::class
        .java
        .getMethod("setOverrideTaskTransition", Boolean::class.javaPrimitiveType)
        .invoke(options, true)
    return options
}

internal fun showOnDisplay(context: Context, activity: PendingIntent, displayId: Int) {
    val options =
        unanimatedLaunchOptions(context, displayId)
            .setPendingIntentBackgroundActivityStartMode(
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
            )
    activity.send(context, 0, null, null, null, null, options.toBundle())
}
