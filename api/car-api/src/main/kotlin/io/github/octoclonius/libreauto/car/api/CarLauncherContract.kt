package io.github.octoclonius.libreauto.car.api

object CarLauncherContract {
    const val SERVICE_INTERFACE = "io.github.octoclonius.libreauto.car.component.CarLauncherService"
    const val BIND_PERMISSION =
        "io.github.octoclonius.libreauto.permission.BIND_CAR_LAUNCHER_SERVICE"

    const val ACTION_CAR_HOME = "io.github.octoclonius.libreauto.car.component.action.CAR_HOME"
    const val START_CAR_HOME_PERMISSION =
        "io.github.octoclonius.libreauto.permission.START_CAR_HOME"
}
