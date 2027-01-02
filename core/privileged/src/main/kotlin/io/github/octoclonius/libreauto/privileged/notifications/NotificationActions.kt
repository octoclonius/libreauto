package io.github.octoclonius.libreauto.privileged.notifications

import android.app.NotificationManager
import android.content.Context
import android.os.ServiceManager
import android.service.notification.NotificationStats
import com.android.internal.statusbar.IStatusBarService
import com.android.internal.statusbar.NotificationVisibility

internal class NotificationActions(context: Context, private val appUserId: Int) {

    companion object {
        private const val UNKNOWN_RANK = -1
        private const val UNKNOWN_COUNT = -1
    }

    private val statusBar =
        IStatusBarService.Stub.asInterface(ServiceManager.getService(Context.STATUS_BAR_SERVICE))
    private val notifications = context.getSystemService(NotificationManager::class.java)

    fun click(requester: String, key: String) {
        enforceNotificationAccess(requester)
        statusBar.onNotificationClick(key, visibility(key))
    }

    fun clear(
        requester: String,
        packageName: String,
        userId: Int,
        key: String,
    ) {
        enforceNotificationAccess(requester)
        statusBar.onNotificationClear(
            packageName,
            userId,
            key,
            NotificationStats.DISMISSAL_SHADE,
            NotificationStats.DISMISS_SENTIMENT_NEUTRAL,
            visibility(key),
            false,
        )
    }

    private fun visibility(key: String): NotificationVisibility =
        NotificationVisibility.obtain(key, UNKNOWN_RANK, UNKNOWN_COUNT, true)

    private fun enforceNotificationAccess(requester: String) {
        val isAllowed =
            notifications.getEnabledNotificationListeners(appUserId).any {
                it.packageName == requester
            }
        if (!isAllowed) throw SecurityException("$requester has no notification access")
    }
}
