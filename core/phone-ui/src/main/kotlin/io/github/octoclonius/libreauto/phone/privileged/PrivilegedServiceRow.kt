package io.github.octoclonius.libreauto.phone.privileged

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.octoclonius.libreauto.phone.R
import io.github.octoclonius.libreauto.phone.designsystem.component.StatusRow
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceState
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceState.Failed

@Composable
internal fun PrivilegedServiceRow(
    state: PrivilegedServiceState,
    onRequestPermission: () -> Unit,
) {
    StatusRow(
        title = stringResource(R.string.porter_title),
        status =
            when (state) {
                PrivilegedServiceState.Stopped -> stringResource(R.string.porter_stopped)
                PrivilegedServiceState.PermissionNeeded ->
                    stringResource(R.string.porter_permission_needed)
                PrivilegedServiceState.Connecting -> stringResource(R.string.porter_connecting)
                is PrivilegedServiceState.Running -> stringResource(R.string.porter_running)
                is Failed ->
                    when (val reason = state.reason) {
                        Failed.Reason.PermissionDenied ->
                            stringResource(R.string.porter_failed_permission_denied)
                        Failed.Reason.PorterOutdated ->
                            stringResource(R.string.porter_failed_porter_outdated)
                        Failed.Reason.AppOutdated ->
                            stringResource(R.string.porter_failed_app_outdated)
                        Failed.Reason.ServiceStopped ->
                            stringResource(R.string.porter_failed_service_stopped)
                        is Failed.Reason.Error ->
                            stringResource(R.string.porter_failed_error, reason.message)
                    }
            },
        onClick =
            if (state == PrivilegedServiceState.PermissionNeeded) onRequestPermission else null,
    )
}
