package io.github.octoclonius.libreauto.privileged.notifications

import android.service.notification.NotificationStats
import android.util.Log
import com.android.internal.statusbar.NotificationVisibility
import io.github.octoclonius.libreauto.privileged.SystemServices

internal class NotificationActions(private val appUserId: Int) {

    private companion object {
        const val TAG = "NotificationActions"
    }

    private val statusBar by lazy { SystemServices.statusBarService() }
    private val notifications by lazy { SystemServices.notificationManager() }

    fun click(requester: String, key: String, rank: Int, count: Int) {
        if (!hasNotificationAccess(requester)) return
        statusBar.onNotificationClick(key, NotificationVisibility.obtain(key, rank, count, true))
    }

    fun clear(
        requester: String,
        packageName: String,
        userId: Int,
        key: String,
        isHeadsUp: Boolean,
        rank: Int,
        count: Int,
    ) {
        if (!hasNotificationAccess(requester)) return
        statusBar.onNotificationClear(
            packageName,
            userId,
            key,
            if (isHeadsUp) NotificationStats.DISMISSAL_PEEK else NotificationStats.DISMISSAL_SHADE,
            NotificationStats.DISMISS_SENTIMENT_NEUTRAL,
            NotificationVisibility.obtain(key, rank, count, true),
            false,
        )
    }

    fun directReplied(requester: String, key: String) {
        if (!hasNotificationAccess(requester)) return
        statusBar.onNotificationDirectReplied(key)
    }

    private fun hasNotificationAccess(requester: String): Boolean {
        val isAllowed =
            notifications.getEnabledNotificationListeners(appUserId).any {
                it.packageName == requester
            }
        if (!isAllowed) {
            Log.w(TAG, "$requester has no notification access, so it may not act on notifications")
        }
        return isAllowed
    }
}
