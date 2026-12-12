package io.github.octoclonius.libreauto.car

import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.car.api.ICarSystemUiSession
import io.github.octoclonius.libreauto.car.calls.CallScreenEntry
import io.github.octoclonius.libreauto.car.calls.CallScreenState
import io.github.octoclonius.libreauto.car.calls.IncomingCallState
import io.github.octoclonius.libreauto.car.calls.callScreenEntry
import io.github.octoclonius.libreauto.car.quicksettings.QuickSettingsState
import io.github.octoclonius.libreauto.car.rail.RailActions
import io.github.octoclonius.libreauto.car.rail.RailState
import io.github.octoclonius.libreauto.projection.calls.PhoneCall
import kotlinx.coroutines.flow.StateFlow

internal class CarNavigation(
    private val session: ICarSystemUiSession,
    private val tasks: StateFlow<CarTasksState>,
    private val surface: StateFlow<SystemUiSurface?>,
    private val rail: RailState,
    private val quickSettings: QuickSettingsState,
    private val callScreen: CallScreenState,
    private val incomingCall: IncomingCallState,
) : RailActions {

    override fun onAppsButton() {
        quickSettings.close()
        if (callScreen.close() || isAppInFront()) showHome() else session.showAllApps()
    }

    fun onHomeButton() {
        rail.cancelClosing()
        quickSettings.close()
        callScreen.close()
        showHome()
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
        quickSettings.toggle()
    }

    override fun onAppLongClick(task: CarTask) {
        quickSettings.close()
        rail.startClosing(task.taskId)
    }

    override fun onAppClick(task: CarTask) {
        quickSettings.close()
        callScreen.close()
        session.showTask(task.taskId)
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
        if (surface.value == null) {
            rail.cancelClosing()
            return
        }
        rail.onClosed(task.taskId)
        if (tasks.value.frontTaskId == task.taskId) session.showHome()
        session.closeTask(task.taskId)
    }

    private fun isAppInFront(): Boolean = tasks.value.frontTaskId != null

    private fun showHome() {
        session.showHome()
    }
}
