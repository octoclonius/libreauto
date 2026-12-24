package io.github.octoclonius.libreauto.privileged.notifications

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.os.ServiceManager
import android.service.notification.NotificationStats
import android.util.Log
import com.android.internal.statusbar.IStatusBarService
import com.android.internal.statusbar.NotificationVisibility

internal class NotificationActions(context: Context, private val appUserId: Int) {

    companion object {
        private const val TAG = "NotificationActions"
        private const val UNKNOWN_RANK = -1
        private const val UNKNOWN_COUNT = -1
        private val getEnabledNotificationListeners by lazy {
            NotificationManager::class
                .java
                .getMethod("getEnabledNotificationListeners", Int::class.javaPrimitiveType)
        }
    }

    private val statusBar by lazy {
        val name = Context::class.java.getField("STATUS_BAR_SERVICE").get(null) as String
        IStatusBarService.Stub.asInterface(ServiceManager.getService(name))
    }
    private val notifications = context.getSystemService(NotificationManager::class.java)

    fun click(requester: String, key: String) {
        if (!hasNotificationAccess(requester)) return
        statusBar.onNotificationClick(key, visibility(key))
    }

    fun clear(
        requester: String,
        packageName: String,
        userId: Int,
        key: String,
        isHeadsUp: Boolean,
    ) {
        if (!hasNotificationAccess(requester)) return
        statusBar.onNotificationClear(
            packageName,
            userId,
            key,
            if (isHeadsUp) NotificationStats.DISMISSAL_PEEK else NotificationStats.DISMISSAL_SHADE,
            NotificationStats.DISMISS_SENTIMENT_NEUTRAL,
            visibility(key),
            false,
        )
    }

    fun directReplied(requester: String, key: String) {
        if (!hasNotificationAccess(requester)) return
        statusBar.onNotificationDirectReplied(key)
    }

    private fun visibility(key: String): NotificationVisibility =
        NotificationVisibility.obtain(key, UNKNOWN_RANK, UNKNOWN_COUNT, true)

    private fun hasNotificationAccess(requester: String): Boolean {
        val listeners = getEnabledNotificationListeners.invoke(notifications, appUserId) as List<*>
        val isAllowed = listeners.any { (it as ComponentName).packageName == requester }
        if (!isAllowed) {
            Log.w(TAG, "$requester has no notification access, so it may not act on notifications")
        }
        return isAllowed
    }
}
