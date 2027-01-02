package io.github.octoclonius.libreauto.systemui

import android.app.PendingIntent
import android.content.Context
import android.util.Log
import io.github.octoclonius.libreauto.car.component.CarSystemUiSession
import io.github.octoclonius.libreauto.car.component.CarTask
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
    private val isAllAppsOpen: StateFlow<Boolean>,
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
        val wasInCallScreen = callScreen.close()
        when {
            tasks.value.isAppInFront -> session.showHome()
            isAllAppsOpen.value -> session.closeAllApps()
            !wasInCallScreen -> session.openAllApps()
        }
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

    fun onBackButton(): Boolean = rail.cancelClosing() || quickSettings.close() || callScreen.back()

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
            replacedOnCluster(tasks.value).forEach(session::showTask)
            session.stackTaskOnCluster(task)
        } else {
            session.showTask(task)
        }
    }

    fun onShowPage(page: PendingIntent) {
        onCloseSystemDialogs()
        session.showActivity(page)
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
        session.closeTask(task)
    }
}

internal fun movesToCluster(
    tappedTaskId: Int,
    tasks: CarTasksState,
    isAppCovered: Boolean,
    isClusterProjected: Boolean,
): Boolean = isClusterProjected && !isAppCovered && tasks.frontTaskId == tappedTaskId

internal fun replacedOnCluster(tasks: CarTasksState): List<CarTask> =
    tasks.tasks.filter { it.isOnCluster }.asReversed()
