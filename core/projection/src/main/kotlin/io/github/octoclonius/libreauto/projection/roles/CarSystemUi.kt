package io.github.octoclonius.libreauto.projection.roles

import android.content.ComponentName
import io.github.octoclonius.libreauto.projection.trust.PackageChoice

data class CarSystemUi(
    override val choice: PackageChoice,
    override val service: ComponentName,
    val uid: Int,
) : CarComponent
