package io.github.octoclonius.libreauto.phone.connection

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.octoclonius.libreauto.phone.R
import io.github.octoclonius.libreauto.phone.customization.outdatedMessage
import io.github.octoclonius.libreauto.phone.designsystem.component.StatusRow
import io.github.octoclonius.libreauto.projection.CarConnectionState

@Composable
internal fun CarRow(car: CarUiState) {
    val outdated =
        car.components.mapNotNull { outdatedMessage(it) }.joinToString("\n").ifEmpty { null }
    StatusRow(
        title = stringResource(R.string.car_title),
        status =
            when (val connection = car.connection) {
                CarConnectionState.Disconnected ->
                    outdated ?: stringResource(R.string.car_disconnected)
                CarConnectionState.Connecting -> stringResource(R.string.car_connecting)
                is CarConnectionState.Connected ->
                    connection.car.name ?: stringResource(R.string.car_connected)
                CarConnectionState.Failed -> outdated ?: stringResource(R.string.car_failed)
            },
    )
}
