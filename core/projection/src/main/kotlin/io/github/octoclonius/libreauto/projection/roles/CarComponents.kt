package io.github.octoclonius.libreauto.projection.roles

internal data class CarComponents(val launcher: CarLauncher, val systemUi: CarSystemUi) {
    override fun toString(): String =
        "${launcher.service.flattenToShortString()} and ${systemUi.service.flattenToShortString()}"
}
