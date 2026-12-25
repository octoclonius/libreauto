package io.github.octoclonius.libreauto.systemui.quicksettings

import io.github.octoclonius.libreauto.car.component.CarSystemUiSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class QuickSettingsState(
    scope: CoroutineScope,
    private val session: CarSystemUiSession,
    phoneSettings: PhoneSettingsRepository,
    isOnScreen: StateFlow<Boolean>,
) {

    val settings: Flow<PhoneSettingsState> = phoneSettings.settings

    private val _isOpen = MutableStateFlow(false)
    val isOpen: StateFlow<Boolean> = _isOpen.asStateFlow()

    init {
        scope.launch { isOnScreen.collect { if (!it) close() } }
    }

    fun toggle() {
        _isOpen.update { !it }
    }

    fun close(): Boolean = _isOpen.getAndUpdate { false }

    fun setPhoneSetting(setting: Int, isOn: Boolean) {
        session.setPhoneSetting(setting, isOn)
    }
}
