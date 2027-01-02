package io.github.octoclonius.libreauto.projection.roles

import android.content.pm.ActivityInfo
import io.github.octoclonius.libreauto.car.api.CarLauncherContract

internal class DeclaredComponent(val isExported: Boolean, val permission: String?)

internal fun serviceDeclarationError(service: DeclaredComponent, bindPermission: String): String? =
    when {
        !service.isExported -> "Its service isn't exported"
        service.permission != bindPermission -> "Its service doesn't require $bindPermission"
        else -> null
    }

internal fun carHomeDeclarationError(home: DeclaredComponent, homeLaunchMode: Int): String? =
    when {
        !home.isExported -> "Its car home isn't exported"
        home.permission != CarLauncherContract.START_CAR_HOME_PERMISSION ->
            "Its car home doesn't require ${CarLauncherContract.START_CAR_HOME_PERMISSION}"
        homeLaunchMode == ActivityInfo.LAUNCH_SINGLE_TASK ||
            homeLaunchMode == ActivityInfo.LAUNCH_SINGLE_INSTANCE ->
            "Its car home is singleTask or singleInstance, which Android replaces with its own " +
                "secondary home"
        else -> null
    }
