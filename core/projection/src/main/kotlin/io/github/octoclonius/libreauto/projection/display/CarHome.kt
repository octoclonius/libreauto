package io.github.octoclonius.libreauto.projection.display

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent

internal class CarHome(context: Context, val component: ComponentName) {

    val intent: PendingIntent =
        activity(context, Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME))

    val openAllAppsIntent: PendingIntent = activity(context, Intent(Intent.ACTION_ALL_APPS))

    private fun activity(context: Context, intent: Intent): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            intent
                .setComponent(component)
                .addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                ),
            PendingIntent.FLAG_IMMUTABLE,
        )
}
