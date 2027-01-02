package io.github.octoclonius.libreauto.systemui.quicksettings

import io.github.octoclonius.libreauto.car.component.CarSystemUiSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update

internal typealias PhoneSettingSetter = CarSystemUiSession.(isEnabled: Boolean) -> Unit

internal class QuickSettingsState(
    private val session: CarSystemUiSession,
    phoneSettings: PhoneSettingsRepository,
) {

    val settings: Flow<PhoneSettingsState> = phoneSettings.settings

    private val _isOpen = MutableStateFlow(false)
    val isOpen: StateFlow<Boolean> = _isOpen.asStateFlow()

    fun toggle() {
        _isOpen.update { !it }
    }

    fun close(): Boolean = _isOpen.getAndUpdate { false }

    fun setPhoneSetting(setter: PhoneSettingSetter, isOn: Boolean) {
        session.setter(isOn)
    }
}
