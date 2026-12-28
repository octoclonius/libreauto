package io.github.octoclonius.libreauto.projection.roles

import android.content.ComponentName
import io.github.octoclonius.libreauto.projection.trust.PackageChoice

data class CarLauncher(
    override val choice: PackageChoice,
    override val service: ComponentName,
    val home: ComponentName,
) : CarComponent
