package io.github.octoclonius.libreauto.projection.display

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

// TODO: https://issuetracker.google.com/issues/600036588
internal class ClusterBlankActivity : Activity() {

    companion object {
        internal fun pendingIntent(context: Context): PendingIntent =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, ClusterBlankActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK),
                PendingIntent.FLAG_IMMUTABLE,
            )
    }
}
