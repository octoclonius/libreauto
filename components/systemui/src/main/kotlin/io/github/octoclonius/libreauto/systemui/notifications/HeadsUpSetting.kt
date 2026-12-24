package io.github.octoclonius.libreauto.systemui.notifications

import android.content.ContentResolver
import android.provider.Settings
import io.github.octoclonius.libreauto.systemui.globalSettingTriggers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private const val HEADS_UP_NOTIFICATIONS_ENABLED = "heads_up_notifications_enabled"
private const val HEADS_UP_OFF = 0

internal fun isHeadsUpEnabled(resolver: ContentResolver): Boolean =
    Settings.Global.getInt(resolver, HEADS_UP_NOTIFICATIONS_ENABLED, HEADS_UP_OFF) != HEADS_UP_OFF

internal fun headsUpEnabled(resolver: ContentResolver): Flow<Boolean> =
    globalSettingTriggers(resolver, HEADS_UP_NOTIFICATIONS_ENABLED)
        .map { isHeadsUpEnabled(resolver) }
        .distinctUntilChanged()
