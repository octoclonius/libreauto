package io.github.octoclonius.libreauto.projection.privileged

import io.github.octoclonius.libreauto.privileged.api.IPrivilegedService

sealed interface PrivilegedServiceState {
    data object Stopped : PrivilegedServiceState

    data object PermissionNeeded : PrivilegedServiceState

    data object Connecting : PrivilegedServiceState

    class Running internal constructor(internal val service: IPrivilegedService) :
        PrivilegedServiceState

    data class Failed(val reason: Reason) : PrivilegedServiceState {
        sealed interface Reason {
            data object PermissionDenied : Reason

            data object PorterOutdated : Reason

            data object AppOutdated : Reason

            data object ServiceStopped : Reason

            data class Error(val message: String) : Reason
        }
    }
}
