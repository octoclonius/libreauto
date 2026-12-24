package io.github.octoclonius.libreauto.projection.display

import android.app.PendingIntent
import io.github.octoclonius.libreauto.privileged.api.ICarDisplaySession
import io.github.octoclonius.libreauto.projection.privileged.call
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class CarDisplayState(val id: Int, val carDensity: Int)

internal class CarDisplay(val home: CarHome) {
    private val _state = MutableStateFlow<CarDisplayState?>(null)
    val state: StateFlow<CarDisplayState?> = _state.asStateFlow()

    private val _carDensity = MutableStateFlow<Int?>(null)
    val carDensity: StateFlow<Int?> = _carDensity.asStateFlow()

    @Volatile private var session: ICarDisplaySession? = null

    fun showHome() {
        call("show the home") { it.showActivity(home.intent) }
    }

    fun showAllApps() {
        call("show all apps") { it.showActivity(home.allAppsIntent) }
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
        session?.call(action, block)

    fun onCarDensity(carDensity: Int?) {
        _carDensity.value = carDensity
    }

    fun onCreated(session: ICarDisplaySession, id: Int, carDensity: Int) {
        this.session = session
        _state.value = CarDisplayState(id, carDensity)
    }

    fun onReleased(id: Int) {
        if (_state.value?.id != id) return
        session = null
        _state.value = null
    }
}
