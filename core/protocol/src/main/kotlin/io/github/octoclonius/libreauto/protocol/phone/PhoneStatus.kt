package io.github.octoclonius.libreauto.protocol.phone

import io.github.octoclonius.libreauto.protocol.control.ServiceDiscoveryResponse
import io.github.octoclonius.libreauto.protocol.control.serviceChannel
import okio.ByteString.Companion.toByteString

private const val UNREPORTED_SIGNAL_STRENGTH = 0

object PhoneStatusState {
    const val UNKNOWN = 0
    const val IN_CALL = 1
    const val ON_HOLD = 2
    const val INACTIVE = 3
    const val INCOMING = 4
    const val CONFERENCED = 5
    const val MUTED = 6
}

fun phoneStatusChannel(response: ServiceDiscoveryResponse): Int? =
    serviceChannel(response) { it.phone_status_service != null }

fun phoneStatusCall(
    state: Int,
    callDurationSeconds: Int,
    callerNumber: String,
    callerId: String,
    callerNumberType: String,
    callerThumbnail: ByteArray?,
): PhoneStatus.Call =
    PhoneStatus.Call(
        phone_state = state,
        call_duration_seconds = callDurationSeconds,
        caller_number = callerNumber,
        caller_id = callerId,
        caller_number_type = callerNumberType,
        caller_thumbnail = callerThumbnail?.toByteString(),
    )

fun phoneStatus(calls: List<PhoneStatus.Call>): ByteArray =
    PhoneStatus(calls = calls, signal_strength = UNREPORTED_SIGNAL_STRENGTH).encode()
