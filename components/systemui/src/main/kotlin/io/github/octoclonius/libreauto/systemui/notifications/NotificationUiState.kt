package io.github.octoclonius.libreauto.systemui.notifications

import android.graphics.drawable.Drawable

internal sealed interface NotificationIcon {
    class App(val drawable: Drawable) : NotificationIcon

    class Small(val drawable: Drawable) : NotificationIcon
}

internal data class NotificationUiState(
    val notification: PhoneNotification,
    val appName: String,
    val icon: NotificationIcon?,
)
