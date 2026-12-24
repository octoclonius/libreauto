package io.github.octoclonius.libreauto.privileged.display

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context

internal fun unanimatedLaunchOptions(context: Context, displayId: Int): ActivityOptions =
    ActivityOptions.makeCustomAnimation(context, 0, 0)
        .setLaunchDisplayId(displayId)
        .setOverrideTaskTransition(true)

internal fun showOnDisplay(context: Context, activity: PendingIntent, displayId: Int) {
    val options =
        unanimatedLaunchOptions(context, displayId)
            .setPendingIntentBackgroundActivityStartMode(
                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
            )
    activity.send(context, 0, null, null, null, null, options.toBundle())
}
