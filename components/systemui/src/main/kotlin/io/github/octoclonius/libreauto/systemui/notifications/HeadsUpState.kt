package io.github.octoclonius.libreauto.systemui.notifications

import android.content.Context
import android.os.SystemClock
import android.view.accessibility.AccessibilityManager
import androidx.compose.ui.geometry.Rect
import io.github.octoclonius.libreauto.systemui.calls.PhoneCall
import io.github.octoclonius.libreauto.systemui.isInLockTaskMode
import io.github.octoclonius.libreauto.systemui.overlay.isTouchAccepted
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private class HeadsUpAlert(val key: String, val shownAtMillis: Long)

internal class HeadsUpState(
    private val context: Context,
    scope: CoroutineScope,
    private val repository: NotificationRepository,
    private val notifications: NotificationsState,
    private val popUpCall: StateFlow<PhoneCall?>,
    private val isQuickSettingsOpen: StateFlow<Boolean>,
) {

    companion object {
        private const val HUN_DEFAULT_HEADS_UP_TIMEOUT_MILLIS = 8_000
    }

    private val accessibility = context.getSystemService(AccessibilityManager::class.java)
    private val alert = MutableStateFlow<HeadsUpAlert?>(null)
    private val heldAlert = MutableStateFlow<HeadsUpAlert?>(null)
    private var waitingAlertKey: String? = null

    val headsUp: StateFlow<NotificationUiState?> =
        combine(alert, notifications.notifications) { shown, list ->
                shown?.let { list.firstOrNull { item -> item.notification.key == it.key } }
            }
            .stateIn(scope, SharingStarted.Eagerly, null)

    private val _bounds = MutableStateFlow<Rect?>(null)
    val bounds: StateFlow<Rect?> = _bounds.asStateFlow()

    init {
        scope.launch { repository.alerts.collect { show(it.key) } }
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
                if (list.none { it.key == shown.key }) hide()
            }
        }
        scope.launch {
            popUpCall.collect { call ->
                if (call != null) {
                    hide()
                } else {
                    val key = waitingAlertKey ?: return@collect
                    waitingAlertKey = null
                    if (repository.notifications.value.any { it.key == key }) show(key)
                }
            }
        }
        scope.launch { repository.isHeadsUpEnabled.collect { if (!it) hide() } }
        scope.launch { isQuickSettingsOpen.collect { if (it) hide() } }
    }

    fun open(item: NotificationUiState) {
        val shown = alert.value
        val isAccepted =
            shown == null || isTouchAccepted(shown.shownAtMillis, SystemClock.elapsedRealtime())
        if (isAccepted && notifications.open(item)) hide()
    }

    fun dismiss(item: NotificationUiState) {
        hide()
        notifications.dismiss(item, isHeadsUp = true)
    }

    fun hide() {
        alert.value = null
    }

    fun hold(isHeld: Boolean) {
        heldAlert.value = if (isHeld) alert.value else null
    }

    fun onBounds(bounds: Rect?) {
        _bounds.value = bounds
    }

    private fun show(key: String) {
        if (popUpCall.value != null) {
            waitingAlertKey = key
            return
        }
        if (isQuickSettingsOpen.value || isInLockTaskMode(context)) return
        alert.value = HeadsUpAlert(key, SystemClock.elapsedRealtime())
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
