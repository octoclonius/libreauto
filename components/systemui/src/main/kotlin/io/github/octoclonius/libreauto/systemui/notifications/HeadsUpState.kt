package io.github.octoclonius.libreauto.systemui.notifications

import android.content.Context
import android.os.SystemClock
import android.view.accessibility.AccessibilityManager
import androidx.compose.ui.geometry.Rect
import io.github.octoclonius.libreauto.systemui.calls.CallUiState
import io.github.octoclonius.libreauto.systemui.isInLockTaskMode
import io.github.octoclonius.libreauto.systemui.overlay.isTouchAccepted
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest

private class HeadsUpAlert(val key: String, val shownAtMillis: Long)

@OptIn(ExperimentalCoroutinesApi::class)
internal class HeadsUpState(
    private val context: Context,
    scope: CoroutineScope,
    private val repository: NotificationRepository,
    private val notifications: NotificationsState,
    private val incomingCall: StateFlow<CallUiState?>,
    private val isQuickSettingsOpen: StateFlow<Boolean>,
    private val isVisible: Flow<Boolean>,
) {

    companion object {
        private const val HUN_DEFAULT_HEADS_UP_TIMEOUT_MILLIS = 8_000
    }

    private val accessibility = context.getSystemService(AccessibilityManager::class.java)
    private val isHeld = MutableStateFlow(false)
    private val hides = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    private val alert: StateFlow<HeadsUpAlert?> =
        repository.alertedKeys
            .transformLatest { key ->
                if (incomingCall.value != null) {
                    emit(null)
                    incomingCall.first { it == null }
                }
                if (!isQuickSettingsOpen.value && !isInLockTaskMode(context)) {
                    emit(HeadsUpAlert(key, SystemClock.elapsedRealtime()))
                    awaitEnd(key)
                }
                emit(null)
            }
            .stateIn(scope, SharingStarted.Eagerly, null)

    val headsUp: StateFlow<NotificationUiState?> =
        combine(alert, notifications.notifications) { shown, list ->
                shown?.let { list.firstOrNull { item -> item.notification.key == it.key } }
            }
            .stateIn(scope, SharingStarted.Eagerly, null)

    private val _bounds = MutableStateFlow<Rect?>(null)
    val bounds: StateFlow<Rect?> = _bounds.asStateFlow()

    fun open(item: NotificationUiState) {
        val shown = alert.value
        val isAccepted =
            shown == null || isTouchAccepted(shown.shownAtMillis, SystemClock.elapsedRealtime())
        if (isAccepted && notifications.open(item)) hide()
    }

    fun dismiss(item: NotificationUiState) {
        hide()
        notifications.dismiss(item)
    }

    fun hide() {
        hides.tryEmit(Unit)
    }

    fun hold(isHeld: Boolean) {
        this.isHeld.value = isHeld
    }

    fun onBounds(bounds: Rect?) {
        _bounds.value = bounds
    }

    private suspend fun awaitEnd(key: String) {
        merge(
                timeouts(),
                hides,
                incomingCall.filterNotNull(),
                isQuickSettingsOpen.filter { it },
                headsUpEnabled(context.contentResolver).filter { !it },
                repository.notifications.filter { list -> list.none { it.key == key } },
            )
            .first()
    }

    private fun timeouts(): Flow<Unit> =
        combine(isHeld, isVisible) { isHeld, isVisible -> isVisible && !isHeld }
            .distinctUntilChanged()
            .transformLatest { isRunning ->
                if (!isRunning) return@transformLatest
                delay(headsUpMillis())
                emit(Unit)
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
