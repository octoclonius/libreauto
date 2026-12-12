package io.github.octoclonius.libreauto.privileged.display

import io.github.octoclonius.libreauto.car.api.START_CAR_HOME

internal class DeclaredHome(val isExported: Boolean, val permission: String?)

internal fun resizeRequestError(width: Int, height: Int, densityDpi: Int): String? =
    when {
        width <= 0 || height <= 0 -> "The display size ${width}x$height is empty"
        densityDpi <= 0 -> "The display density $densityDpi isn't positive"
        else -> null
    }

internal fun displayRequestError(
    width: Int,
    height: Int,
    densityDpi: Int,
    homeName: String,
    home: DeclaredHome?,
): String? =
    when {
        width <= 0 || height <= 0 -> "The display size ${width}x$height is empty"
        densityDpi <= 0 -> "The display density $densityDpi isn't positive"
        home == null -> "The home $homeName doesn't exist"
        !home.isExported -> "The home $homeName isn't exported"
        home.permission != START_CAR_HOME -> "The home $homeName doesn't require $START_CAR_HOME"
        else -> null
    }
