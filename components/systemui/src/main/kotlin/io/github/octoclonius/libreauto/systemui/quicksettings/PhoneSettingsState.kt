package io.github.octoclonius.libreauto.systemui.quicksettings

internal data class PhoneSettingsState(
    val isWifiOn: Boolean,
    val isBluetoothOn: Boolean,
    val isBluetoothToggleAllowed: Boolean,
    val isMobileDataOn: Boolean?,
    val isAirplaneModeOn: Boolean,
    val isDoNotDisturbOn: Boolean,
    val isDoNotDisturbToggleAllowed: Boolean,
    val isLocationOn: Boolean,
)
