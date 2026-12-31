package io.github.octoclonius.libreauto.projection.roles

internal class CarApiLevels(val min: Int, val latest: Int) {
    fun isTooOldFor(peer: CarApiLevels): Boolean = latest < peer.min
}
