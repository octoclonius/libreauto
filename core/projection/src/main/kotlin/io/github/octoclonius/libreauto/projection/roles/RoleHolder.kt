package io.github.octoclonius.libreauto.projection.roles

import android.content.ComponentName
import io.github.octoclonius.libreauto.projection.trust.PackageChoice

interface RoleHolder {
    val choice: PackageChoice
    val name: String
    val settings: ComponentName?
}
