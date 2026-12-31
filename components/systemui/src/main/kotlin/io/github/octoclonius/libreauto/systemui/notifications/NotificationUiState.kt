package io.github.octoclonius.libreauto.systemui.notifications

import android.graphics.drawable.Drawable
import io.github.octoclonius.libreauto.car.designsystem.icon.CarIcon

internal sealed interface NotificationIcon {
    class App(val icon: CarIcon) : NotificationIcon

    class Small(val drawable: Drawable) : NotificationIcon
}

internal data class NotificationUiState(
    val notification: PhoneNotification,
    val appName: String,
    val icon: NotificationIcon?,
)
