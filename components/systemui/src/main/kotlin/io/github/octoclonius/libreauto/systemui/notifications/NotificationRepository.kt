package io.github.octoclonius.libreauto.systemui.notifications

import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.NotificationListenerService.Ranking
import android.service.notification.NotificationListenerService.RankingMap
import android.service.notification.StatusBarNotification
import android.util.Log
import io.github.octoclonius.libreauto.triggers.broadcastTriggers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class NotificationRepository(context: Context, externalScope: CoroutineScope) {

    companion object {
        private const val TAG = "NotificationRepository"
        private const val ACTION_NOTIFICATION_LISTENER_ENABLED_CHANGED =
            "android.app.action.NOTIFICATION_LISTENER_ENABLED_CHANGED"
    }

    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    val notificationListener = ComponentName(context, NotificationListener::class.java)

    private val isAccessGranted: Flow<Boolean> =
        broadcastTriggers(context, ACTION_NOTIFICATION_LISTENER_ENABLED_CHANGED)
            .map { notificationManager.isNotificationListenerAccessGranted(notificationListener) }
            .distinctUntilChanged()

    private val _notifications = MutableStateFlow<List<PhoneNotification>>(emptyList())
    val notifications: StateFlow<List<PhoneNotification>> = _notifications.asStateFlow()

    val isHeadsUpEnabled: StateFlow<Boolean> =
        headsUpEnabled(context.contentResolver)
            .stateIn(
                externalScope,
                SharingStarted.Eagerly,
                isHeadsUpEnabled(context.contentResolver),
            )

    private val _alerts =
        MutableSharedFlow<PhoneNotification>(
            extraBufferCapacity = 1,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )
    val alerts: SharedFlow<PhoneNotification> = _alerts.asSharedFlow()

    private val listening = Mutex()
    private var listener: NotificationListenerService? = null
    private val entries = HashMap<String, NotificationEntry>()
    private var ranking: RankingMap? = null
    private var listed: List<NotificationEntry> = emptyList()

    suspend fun listen() {
        listening.withLock {
            try {
                isAccessGranted.collect { isGranted ->
                    if (isGranted) requestRebind()
                    else Log.i(TAG, "No notification access; no phone notifications on the car")
                }
            } finally {
                listener?.let(::unbind)
                clear()
            }
        }
    }

    fun onConnected(listener: NotificationListenerService) {
        if (!listening.isLocked) {
            Log.i(TAG, "No car session; unbinding the notification listener")
            unbind(listener)
            return
        }
        this.listener = listener
        entries.clear()
        listenerCall("read the phone's notifications") { listener.activeNotifications }
            ?.forEach { entries[it.key] = NotificationEntry(it) }
        ranking = listenerCall("read the notification ranking") { listener.currentRanking }
        publish()
    }

    fun onDisconnected(listener: NotificationListenerService) {
        if (this.listener === listener) clear()
    }

    fun onPosted(posted: StatusBarNotification, ranking: RankingMap) {
        val entry = NotificationEntry(posted)
        entry.hasInterrupted = entries.put(posted.key, entry)?.hasInterrupted == true
        this.ranking = ranking
        publish()
        val postedRanking = ranking.of(posted.key) ?: return
        val isAlert =
            isAlerting(
                isHeadsUpEnabled = isHeadsUpEnabled.value,
                importance = postedRanking.importance,
                isPeekSuppressed =
                    (postedRanking.suppressedVisualEffects and
                        NotificationManager.Policy.SUPPRESSED_EFFECT_PEEK) != 0,
                isGroupAlertSuppressed = entry.isGroupAlertSuppressed,
                isSilent = entry.isSilent,
                isTooOld =
                    isTooOldToAlert(
                        whenMillis = entry.whenMillis,
                        nowMillis = System.currentTimeMillis(),
                        hasFullScreenIntent = entry.hasFullScreenIntent,
                        isForegroundService = entry.isForegroundService,
                        isUserInitiatedJob = entry.isUserInitiatedJob,
                    ),
                hasInterrupted = entry.hasInterrupted,
                isOnlyAlertOnce = entry.isOnlyAlertOnce,
            )
        if (!isAlert) return
        val target = headsUpTarget(entry, listed) ?: return
        entry.hasInterrupted = true
        _alerts.tryEmit(target.notification)
    }

    fun onRemoved(removed: StatusBarNotification, ranking: RankingMap) {
        entries.remove(removed.key)
        this.ranking = ranking
        publish()
    }

    fun onRankingUpdate(ranking: RankingMap) {
        this.ranking = ranking
        publish()
    }

    private fun requestRebind() {
        listenerCall("rebind the notification listener") {
            NotificationListenerService.requestRebind(notificationListener)
        }
    }

    private fun unbind(listener: NotificationListenerService) {
        requestRebind()
        listenerCall("unbind the notification listener") { listener.requestUnbind() }
    }

    private fun clear() {
        listener = null
        entries.clear()
        ranking = null
        publish()
    }

    private fun publish() {
        val current = ranking
        listed = if (current == null) emptyList() else listed(current)
        _notifications.value = listed.map { it.notification }
    }

    private fun listed(current: RankingMap): List<NotificationEntry> =
        withoutCoveredSummaries(
            current.orderedKeys.mapNotNull { key ->
                entries[key]?.takeIf { entry ->
                    isListed(
                        isOngoing = entry.isOngoing,
                        isNonDismissable = entry.isNonDismissable,
                        isMedia = entry.isMedia,
                        isHiddenOnPhone = current.of(key)?.isHiddenOnPhone() ?: true,
                    )
                }
            }
        )

    private fun <T> listenerCall(action: String, call: () -> T): T? =
        try {
            call()
        } catch (e: RuntimeException) {
            Log.w(TAG, "Couldn't $action", e)
            null
        }
}

private class NotificationEntry(posted: StatusBarNotification) : GroupedNotification {

    companion object {
        private const val FLAG_NO_DISMISS = 0x00002000
        private const val FLAG_USER_INITIATED_JOB = 0x00008000
        private const val FLAG_SILENT = 0x00020000
        private const val EXTRA_BUILDER_APPLICATION_INFO = "android.appInfo"
        private const val EXTRA_SUBSTITUTE_APP_NAME = "android.substName"
    }

    private val flags = posted.notification.flags
    val key: String = posted.key
    val notification =
        PhoneNotification(
            key = posted.key,
            packageName = posted.packageName,
            user = posted.user,
            app =
                posted.notification.extras.getParcelable(
                    EXTRA_BUILDER_APPLICATION_INFO,
                    ApplicationInfo::class.java,
                ),
            substituteAppName =
                posted.notification.extras.getString(EXTRA_SUBSTITUTE_APP_NAME)?.ifEmpty { null },
            title = posted.notification.extras.text(Notification.EXTRA_TITLE),
            text = posted.notification.extras.text(Notification.EXTRA_TEXT),
            smallIcon = posted.notification.smallIcon,
            prefersSmallIcon =
                posted.notification.extras.getBoolean(Notification.EXTRA_PREFER_SMALL_ICON),
            contentIntent =
                posted.notification.contentIntent ?: posted.notification.fullScreenIntent,
        )
    override val groupKey: String = posted.groupKey
    override val isGroupSummary = (flags and Notification.FLAG_GROUP_SUMMARY) != 0
    override val whenMillis = posted.notification.`when`
    val isOngoing = posted.isOngoing
    val isNonDismissable = (flags and FLAG_NO_DISMISS) != 0
    val isMedia = posted.notification.extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
    val isOnlyAlertOnce = (flags and Notification.FLAG_ONLY_ALERT_ONCE) != 0
    val isSilent = (flags and FLAG_SILENT) != 0
    val hasFullScreenIntent = posted.notification.fullScreenIntent != null
    val isForegroundService = (flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
    val isUserInitiatedJob = (flags and FLAG_USER_INITIATED_JOB) != 0
    var hasInterrupted = false
    val isGroupAlertSuppressed =
        isGroupAlertSuppressed(
            isInGroup = posted.notification.group != null,
            isGroupSummary = isGroupSummary,
            groupAlertBehavior = posted.notification.groupAlertBehavior,
        )
}

private fun Bundle.text(key: String): String = getCharSequence(key)?.toString().orEmpty()

private fun RankingMap.of(key: String): Ranking? = Ranking().takeIf { getRanking(key, it) }

private fun Ranking.isHiddenOnPhone(): Boolean =
    isSuspended ||
        (suppressedVisualEffects and
            NotificationManager.Policy.SUPPRESSED_EFFECT_NOTIFICATION_LIST) != 0
