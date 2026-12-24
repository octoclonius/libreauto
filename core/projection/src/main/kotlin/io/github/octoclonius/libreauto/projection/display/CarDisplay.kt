package io.github.octoclonius.libreauto.projection.display

import android.app.PendingIntent
import io.github.octoclonius.libreauto.privileged.api.ICarDisplaySession
import io.github.octoclonius.libreauto.projection.privileged.call
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class CarDisplay(val home: CarHome) {
    private val _session = MutableStateFlow<ICarDisplaySession?>(null)
    val session: StateFlow<ICarDisplaySession?> = _session.asStateFlow()

    private val _carDensity = MutableStateFlow<Int?>(null)
    val carDensity: StateFlow<Int?> = _carDensity.asStateFlow()

    fun showHome() {
        call("show the home") { it.showActivity(home.intent) }
    }

    fun toggleAllApps() {
        call("open or close all apps") { it.showActivity(home.allAppsIntent) }
    }

    fun showActivity(activity: PendingIntent) {
        call("show an activity") { it.showActivity(activity) }
    }

    fun focus() {
        call("focus the car display") { it.focus() }
    }

    fun sendKey(keyCode: Int) {
        call("take the key $keyCode") { it.sendKey(keyCode) }
    }

    fun <T> call(action: String, block: (ICarDisplaySession) -> T): T? =
        session.value?.call(action, block)

    fun onCarDensity(carDensity: Int?) {
        _carDensity.value = carDensity
    }

    fun onCreated(session: ICarDisplaySession) {
        _session.value = session
    }

    fun onReleased() {
        _session.value = null
    }
}
