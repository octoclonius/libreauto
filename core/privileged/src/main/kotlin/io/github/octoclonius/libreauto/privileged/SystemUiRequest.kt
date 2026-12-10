package io.github.octoclonius.libreauto.privileged

import io.github.octoclonius.libreauto.car.api.BIND_CAR_SYSTEM_UI_SERVICE

internal class DeclaredSystemUi(val isExported: Boolean, val permission: String?, val uid: Int)

internal fun systemUiRequestError(packageName: String, systemUi: DeclaredSystemUi?): String? =
    when {
        systemUi == null -> "$packageName has no car system UI service"
        !systemUi.isExported -> "$packageName's car system UI service isn't exported"
        systemUi.permission != BIND_CAR_SYSTEM_UI_SERVICE ->
            "$packageName's car system UI service doesn't require $BIND_CAR_SYSTEM_UI_SERVICE"
        else -> null
    }
