package io.github.octoclonius.libreauto.projection.roles

import android.content.ComponentName
import io.github.octoclonius.libreauto.projection.trust.PackageChoice

interface CarComponent {
    val choice: PackageChoice
    val service: ComponentName
    val uid: Int
}
