package io.github.octoclonius.libreauto.privileged.display

import io.github.octoclonius.libreauto.car.api.CarLauncherContract

internal class DeclaredHome(val isExported: Boolean, val permission: String?)

internal fun displayRequestError(homeName: String, home: DeclaredHome?): String? =
    when {
        home == null -> "The home $homeName doesn't exist"
        !home.isExported -> "The home $homeName isn't exported"
        home.permission != CarLauncherContract.START_CAR_HOME_PERMISSION ->
            "The home $homeName doesn't require ${CarLauncherContract.START_CAR_HOME_PERMISSION}"
        else -> null
    }
