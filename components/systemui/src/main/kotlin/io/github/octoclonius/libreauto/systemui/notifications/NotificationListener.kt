package io.github.octoclonius.libreauto.systemui.notifications

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import io.github.octoclonius.libreauto.systemui.systemUiContainer

internal class NotificationListener : NotificationListenerService() {

    companion object {
        private const val TAG = "NotificationListener"
    }

    private val notifications: NotificationRepository
        get() = systemUiContainer.notificationRepository

    override fun onListenerConnected() {
        Log.i(TAG, "Android connected the notification listener")
        notifications.onConnected(this)
    }

    override fun onListenerDisconnected() {
        Log.i(TAG, "Android disconnected the notification listener")
        notifications.onDisconnected(this)
    }

    override fun onNotificationPosted(notification: StatusBarNotification, ranking: RankingMap) {
        notifications.onPosted(notification, ranking)
    }

    override fun onNotificationRemoved(notification: StatusBarNotification, ranking: RankingMap) {
        notifications.onRemoved(notification, ranking)
    }

    override fun onNotificationRankingUpdate(ranking: RankingMap) {
        notifications.onRankingUpdate(ranking)
    }
}
