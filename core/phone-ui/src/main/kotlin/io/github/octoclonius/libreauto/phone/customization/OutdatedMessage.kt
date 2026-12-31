package io.github.octoclonius.libreauto.phone.customization

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.octoclonius.libreauto.phone.R
import io.github.octoclonius.libreauto.projection.roles.CarComponentRepository.Holder

@Composable
internal fun outdatedMessage(holder: Holder<*>): String? =
    when (holder.state) {
        is Holder.State.Usable -> null
        Holder.State.ComponentOutdated ->
            stringResource(R.string.car_component_outdated, holder.name)
        Holder.State.AppOutdated -> stringResource(R.string.car_component_app_outdated, holder.name)
    }
