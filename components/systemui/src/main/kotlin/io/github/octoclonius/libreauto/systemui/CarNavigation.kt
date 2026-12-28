package io.github.octoclonius.libreauto.systemui

import android.app.PendingIntent
import android.content.Context
import android.util.Log
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.car.component.CarSystemUiSession
import io.github.octoclonius.libreauto.systemui.calls.CallScreenEntry
import io.github.octoclonius.libreauto.systemui.calls.CallScreenState
import io.github.octoclonius.libreauto.systemui.calls.IncomingCallState
import io.github.octoclonius.libreauto.systemui.calls.PhoneCall
import io.github.octoclonius.libreauto.systemui.calls.callScreenEntry
import io.github.octoclonius.libreauto.systemui.calls.callToShow
import io.github.octoclonius.libreauto.systemui.quicksettings.QuickSettingsState
import io.github.octoclonius.libreauto.systemui.rail.RailActions
import io.github.octoclonius.libreauto.systemui.rail.RailState
import kotlinx.coroutines.flow.StateFlow

internal class CarNavigation(
    private val context: Context,
    private val session: CarSystemUiSession,
    private val tasks: StateFlow<CarTasksState>,
    private val isClusterProjected: StateFlow<Boolean>,
    private val rail: RailState,
    private val quickSettings: QuickSettingsState,
    private val calls: StateFlow<List<PhoneCall>>,
    private val callScreen: CallScreenState,
    private val incomingCall: IncomingCallState,
) : RailActions {

    companion object {
        private const val TAG = "CarNavigation"
    }

    override fun onAppsButton() {
        quickSettings.close()
        if (callScreen.close() || isAppInFront()) session.showHome() else session.toggleAllApps()
    }

    fun onCloseSystemDialogs() {
        rail.cancelClosing()
        quickSettings.close()
        callScreen.close()
    }

    fun onShowInCallScreen() {
        val call = callToShow(calls.value)
        if (call == null) {
            Log.i(TAG, "No call to show on the in-call screen")
            return
        }
        rail.cancelClosing()
        incomingCall.hide()
        quickSettings.close()
        callScreen.open(callScreenEntry(call))
    }

    fun onBackButton() {
        when {
            rail.cancelClosing() -> {}
            quickSettings.close() -> {}
            callScreen.back() -> {}
            else -> session.sendBack()
        }
    }

    override fun onStatusClick() {
        if (isInLockTaskMode(context)) onShowInCallScreen() else quickSettings.toggle()
    }

    override fun onAppLongClick(task: CarTask) {
        quickSettings.close()
        rail.startClosing(task.taskId)
    }

    override fun onAppClick(task: CarTask) {
        quickSettings.close()
        val isAppCovered = callScreen.close()
        if (movesToCluster(task.taskId, tasks.value, isAppCovered, isClusterProjected.value)) {
            session.showTaskOnCluster(task.taskId)
        } else {
            session.showTask(task.taskId)
        }
    }

    fun onPendingIntent(intent: PendingIntent) {
        onCloseSystemDialogs()
        if (intent.isActivity) {
            session.showActivity(intent)
            return
        }
        session.focusCarDisplay()
        try {
            intent.send()
        } catch (e: PendingIntent.CanceledException) {
            Log.w(TAG, "The notification's intent can't be sent anymore", e)
        }
    }

    fun onCallCardClick(call: PhoneCall) {
        quickSettings.close()
        callScreen.open(callScreenEntry(call))
    }

    fun onIncomingCallClick(id: Int) {
        if (!incomingCall.acceptsTouch()) return
        incomingCall.hide()
        quickSettings.close()
        callScreen.open(CallScreenEntry.Ringing(id))
    }

    override fun onAppClose(task: CarTask) {
        rail.onClosed(task.taskId)
        if (tasks.value.frontTaskId == task.taskId) session.showHome()
        session.closeTask(task.taskId)
    }

    private fun isAppInFront(): Boolean = tasks.value.isAppInFront
}

internal fun movesToCluster(
    tappedTaskId: Int,
    tasks: CarTasksState,
    isAppCovered: Boolean,
    isClusterProjected: Boolean,
): Boolean = isClusterProjected && !isAppCovered && tasks.frontTaskId == tappedTaskId
