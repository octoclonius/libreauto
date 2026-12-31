package io.github.octoclonius.libreauto.projection.certificate

import android.content.ComponentName
import io.github.octoclonius.libreauto.projection.roles.RoleHolder
import io.github.octoclonius.libreauto.projection.trust.PackageChoice

data class CertificateProvider(
    override val choice: PackageChoice,
    override val name: String,
    override val settings: ComponentName?,
    internal val authority: String,
) : RoleHolder
