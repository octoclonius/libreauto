package io.github.octoclonius.libreauto.systemui.notifications

import android.content.pm.ApplicationInfo
import android.graphics.drawable.Icon
import android.os.UserHandle
import android.service.notification.StatusBarNotification

internal data class PhoneNotification(
    val posted: StatusBarNotification,
    val key: String,
    val packageName: String,
    val user: UserHandle,
    val app: ApplicationInfo?,
    val substituteAppName: String?,
    val title: String,
    val text: String,
    val smallIcon: Icon?,
    val prefersSmallIcon: Boolean,
)
