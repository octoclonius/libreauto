package io.github.octoclonius.libreauto.privileged.display

import io.github.octoclonius.libreauto.car.api.START_CAR_HOME

internal class DeclaredHome(val isExported: Boolean, val permission: String?)

internal fun displayRequestError(homeName: String, home: DeclaredHome?): String? =
    when {
        home == null -> "The home $homeName doesn't exist"
        !home.isExported -> "The home $homeName isn't exported"
        home.permission != START_CAR_HOME -> "The home $homeName doesn't require $START_CAR_HOME"
        else -> null
    }
