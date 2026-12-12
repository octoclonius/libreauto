package io.github.octoclonius.libreauto.projection.roles

import android.content.pm.ActivityInfo
import io.github.octoclonius.libreauto.car.api.BIND_CAR_LAUNCHER_SERVICE
import io.github.octoclonius.libreauto.car.api.START_CAR_HOME

internal class DeclaredComponent(val isExported: Boolean, val permission: String?)

internal fun carLauncherDeclarationError(
    service: DeclaredComponent,
    home: DeclaredComponent,
    homeLaunchMode: Int,
): String? =
    when {
        !service.isExported -> "Its service isn't exported"
        service.permission != BIND_CAR_LAUNCHER_SERVICE ->
            "Its service doesn't require $BIND_CAR_LAUNCHER_SERVICE"
        !home.isExported -> "Its car home isn't exported"
        home.permission != START_CAR_HOME -> "Its car home doesn't require $START_CAR_HOME"
        homeLaunchMode == ActivityInfo.LAUNCH_SINGLE_TASK ||
            homeLaunchMode == ActivityInfo.LAUNCH_SINGLE_INSTANCE ->
            "Its car home is singleTask or singleInstance, which Android replaces with its own " +
                "secondary home"
        else -> null
    }
