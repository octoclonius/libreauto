package io.github.octoclonius.libreauto.systemui.notifications

import android.app.PendingIntent
import android.content.Context
import android.os.SystemClock
import android.view.accessibility.AccessibilityManager
import io.github.octoclonius.libreauto.car.component.CarSystemUiSession
import io.github.octoclonius.libreauto.systemui.calls.PhoneCall
import io.github.octoclonius.libreauto.systemui.isInLockTaskMode
import io.github.octoclonius.libreauto.systemui.overlay.isTouchAccepted
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val HUN_DEFAULT_HEADS_UP_TIMEOUT_MILLIS = 8_000

private class HeadsUpAlert(val key: String, val shownAtMillis: Long)

internal class NotificationsState(
    scope: CoroutineScope,
    private val context: Context,
    private val repository: NotificationRepository,
    carDensities: Flow<Int>,
    private val session: CarSystemUiSession,
    private val incomingCall: StateFlow<PhoneCall?>,
    private val onContentIntent: (PendingIntent) -> Unit,
) {
    private val uiStateLoader = NotificationUiStateLoader(context)
    private val accessibility = context.getSystemService(AccessibilityManager::class.java)

    private val uiStates: StateFlow<List<NotificationUiState>> =
        combine(repository.notifications, carDensities) { list, carDensity ->
                uiStateLoader.uiStates(list, carDensity)
            }
            .flowOn(Dispatchers.IO)
            .stateIn(scope, SharingStarted.Eagerly, emptyList())

    private val alert = MutableStateFlow<HeadsUpAlert?>(null)
    private val heldAlert = MutableStateFlow<HeadsUpAlert?>(null)
    private var waitingAlertKey: String? = null

    val notifications: StateFlow<List<NotificationUiState>> =
        combine(uiStates, alert) { list, shown ->
                list.filterNot { it.notification.key == shown?.key }
            }
            .stateIn(scope, SharingStarted.Eagerly, emptyList())

    val headsUp: StateFlow<NotificationUiState?> =
        combine(alert, uiStates) { shown, list ->
                shown?.let { list.firstOrNull { item -> item.notification.key == it.key } }
            }
            .stateIn(scope, SharingStarted.Eagerly, null)

    init {
        scope.launch { repository.alerts.collect { showHeadsUp(it.key) } }
        scope.launch {
            combine(alert, heldAlert) { shown, held -> shown?.takeUnless { it === held } }
                .distinctUntilChanged()
                .collectLatest { shown ->
                    if (shown == null) return@collectLatest
                    delay(headsUpMillis())
                    alert.compareAndSet(shown, null)
                }
        }
        scope.launch {
            repository.notifications.collect { list ->
                val shown = alert.value ?: return@collect
                if (list.none { it.key == shown.key }) hideHeadsUp()
            }
        }
        scope.launch {
            incomingCall.collect { call ->
                if (call != null) {
                    hideHeadsUp()
                } else {
                    val key = waitingAlertKey ?: return@collect
                    waitingAlertKey = null
                    if (repository.notifications.value.any { it.key == key }) showHeadsUp(key)
                }
            }
        }
        scope.launch { repository.isHeadsUpEnabled.collect { if (!it) hideHeadsUp() } }
    }

    fun open(item: NotificationUiState) {
        val notification = item.notification
        val contentIntent = notification.contentIntent ?: return
        hideHeadsUp()
        onContentIntent(contentIntent)
        withRank(notification.key) { rank, count ->
            session.onNotificationClick(notification.key, rank, count)
        }
    }

    fun openHeadsUp(item: NotificationUiState) {
        val shown = alert.value
        if (shown == null || isTouchAccepted(shown.shownAtMillis, SystemClock.elapsedRealtime())) {
            open(item)
        }
    }

    fun dismiss(item: NotificationUiState) {
        clear(item.notification, isHeadsUp = false)
    }

    fun dismissHeadsUp(item: NotificationUiState) {
        hideHeadsUp()
        clear(item.notification, isHeadsUp = true)
    }

    fun hideHeadsUp() {
        alert.value = null
    }

    fun holdHeadsUp(isHeld: Boolean) {
        heldAlert.value = if (isHeld) alert.value else null
    }

    private fun showHeadsUp(key: String) {
        if (incomingCall.value != null) {
            waitingAlertKey = key
            return
        }
        if (isInLockTaskMode(context)) return
        alert.value = HeadsUpAlert(key, SystemClock.elapsedRealtime())
    }

    private fun clear(notification: PhoneNotification, isHeadsUp: Boolean) {
        withRank(notification.key) { rank, count ->
            session.onNotificationClear(
                notification.packageName,
                notification.user,
                notification.key,
                isHeadsUp,
                rank,
                count,
            )
        }
    }

    private inline fun withRank(key: String, block: (rank: Int, count: Int) -> Unit) {
        val listed = repository.notifications.value
        val rank = listed.indexOfFirst { it.key == key }
        if (rank >= 0) block(rank, listed.size)
    }

    private fun headsUpMillis(): Long =
        accessibility
            .getRecommendedTimeoutMillis(
                HUN_DEFAULT_HEADS_UP_TIMEOUT_MILLIS,
                AccessibilityManager.FLAG_CONTENT_CONTROLS or
                    AccessibilityManager.FLAG_CONTENT_ICONS or
                    AccessibilityManager.FLAG_CONTENT_TEXT,
            )
            .toLong()
}
