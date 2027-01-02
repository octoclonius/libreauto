package io.github.octoclonius.libreauto.privileged

import io.github.octoclonius.libreauto.car.api.CarSystemUiContract

internal class DeclaredSystemUi(val isExported: Boolean, val permission: String?, val uid: Int)

internal fun systemUiRequestError(packageName: String, systemUi: DeclaredSystemUi?): String? =
    when {
        systemUi == null -> "$packageName has no car system UI service"
        !systemUi.isExported -> "$packageName's car system UI service isn't exported"
        systemUi.permission != CarSystemUiContract.BIND_PERMISSION ->
            "$packageName's car system UI service doesn't require ${CarSystemUiContract.BIND_PERMISSION}"
        else -> null
    }
