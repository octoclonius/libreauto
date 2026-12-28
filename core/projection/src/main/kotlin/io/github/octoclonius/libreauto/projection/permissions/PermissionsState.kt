package io.github.octoclonius.libreauto.projection.permissions

data class PermissionsState(
    val isNearbyDevicesAllowed: Boolean,
    val isContactsAllowed: Boolean,
    val isPhoneAllowed: Boolean,
)
