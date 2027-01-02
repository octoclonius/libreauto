package io.github.octoclonius.libreauto.car.component

import android.app.PendingIntent
import android.service.notification.StatusBarNotification
import android.util.Log
import io.github.octoclonius.libreauto.car.api.ICarSystemUiSession

internal class NotificationOpener(private val session: ICarSystemUiSession) {

    companion object {
        private const val TAG = "NotificationOpener"
    }

    private var lastRequestId = 0
    private val waitingForFocus = HashMap<Int, () -> Unit>()

    fun open(notification: StatusBarNotification): Boolean {
        val intent =
            notification.notification.contentIntent
                ?: notification.notification.fullScreenIntent
                ?: return false
        if (intent.isActivity) {
            callLibreAuto("show a notification's activity") { session.showActivity(intent) }
            reportClick(notification)
        } else {
            val requestId = ++lastRequestId
            waitingForFocus[requestId] = {
                send(intent)
                reportClick(notification)
            }
            callLibreAuto("focus the car display") { session.focusCarDisplay(requestId) }
        }
        return true
    }

    fun onCarDisplayFocused(requestId: Int) {
        waitingForFocus.remove(requestId)?.invoke()
    }

    private fun send(intent: PendingIntent) {
        try {
            intent.send()
        } catch (e: PendingIntent.CanceledException) {
            Log.w(TAG, "The notification's intent can't be sent anymore", e)
        }
    }

    private fun reportClick(notification: StatusBarNotification) {
        callLibreAuto("take a notification click") { session.onNotificationClick(notification.key) }
    }
}
