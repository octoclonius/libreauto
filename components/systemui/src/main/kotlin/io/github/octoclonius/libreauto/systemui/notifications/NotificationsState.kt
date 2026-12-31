package io.github.octoclonius.libreauto.systemui.notifications

import android.app.PendingIntent
import android.content.Context
import io.github.octoclonius.libreauto.car.component.CarSystemUiSession
import io.github.octoclonius.libreauto.triggers.configurationTriggers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal class NotificationsState(
    context: Context,
    scope: CoroutineScope,
    private val session: CarSystemUiSession,
    private val repository: NotificationRepository,
    carDensities: Flow<Int>,
    private val onContentIntent: (PendingIntent) -> Unit,
) {

    private val uiStateLoader = NotificationUiStateLoader(context)

    val notifications: StateFlow<List<NotificationUiState>> =
        combine(repository.notifications, carDensities, configurationTriggers(context)) {
                list,
                carDensity,
                _ ->
                uiStateLoader.uiStates(list, carDensity)
            }
            .flowOn(Dispatchers.IO)
            .stateIn(scope, SharingStarted.Eagerly, emptyList())

    init {
        scope.launch { repository.listen() }
    }

    fun open(item: NotificationUiState): Boolean {
        val notification = item.notification
        val contentIntent = notification.contentIntent ?: return false
        onContentIntent(contentIntent)
        session.onNotificationClick(notification.key)
        return true
    }

    fun dismiss(item: NotificationUiState, isHeadsUp: Boolean = false) {
        val notification = item.notification
        if (repository.notifications.value.none { it.key == notification.key }) return
        session.onNotificationClear(
            notification.packageName,
            notification.user,
            notification.key,
            isHeadsUp,
        )
    }
}
