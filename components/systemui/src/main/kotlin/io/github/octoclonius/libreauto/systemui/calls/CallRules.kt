package io.github.octoclonius.libreauto.systemui.calls

import android.telecom.Call
import android.telecom.CallEndpoint
import android.telecom.DisconnectCause
import android.telecom.TelecomManager
import io.github.octoclonius.libreauto.telecom.isRinging

private const val DISCONNECTED_CALL_SHORT_TIMEOUT_MILLIS = 200L
private const val DISCONNECTED_CALL_MEDIUM_TIMEOUT_MILLIS = 2000L
private const val DISCONNECTED_CALL_LONG_TIMEOUT_MILLIS = 5000L

internal fun callStatus(state: Int): CallStatus? =
    when {
        isRinging(state) -> CallStatus.Ringing
        state == Call.STATE_DIALING || state == Call.STATE_PULLING_CALL -> CallStatus.Dialing
        state == Call.STATE_ACTIVE -> CallStatus.Active
        state == Call.STATE_HOLDING -> CallStatus.Holding
        state == Call.STATE_DISCONNECTING -> CallStatus.Disconnecting
        state == Call.STATE_DISCONNECTED -> CallStatus.Disconnected
        else -> null
    }

internal fun audioOutputType(endpointType: Int): AudioOutputType? =
    when (endpointType) {
        CallEndpoint.TYPE_BLUETOOTH -> AudioOutputType.Bluetooth
        CallEndpoint.TYPE_SPEAKER -> AudioOutputType.Speaker
        CallEndpoint.TYPE_WIRED_HEADSET -> AudioOutputType.WiredHeadset
        CallEndpoint.TYPE_EARPIECE -> AudioOutputType.Earpiece
        else -> null
    }

internal fun disconnectedCallDelayMillis(cause: Int): Long =
    when (cause) {
        DisconnectCause.LOCAL -> DISCONNECTED_CALL_SHORT_TIMEOUT_MILLIS
        DisconnectCause.REMOTE,
        DisconnectCause.ERROR -> DISCONNECTED_CALL_MEDIUM_TIMEOUT_MILLIS
        DisconnectCause.REJECTED,
        DisconnectCause.MISSED,
        DisconnectCause.CANCELED -> 0L
        else -> DISCONNECTED_CALL_LONG_TIMEOUT_MILLIS
    }

internal fun callCapabilities(capabilities: Int, hasConferenceableCall: Boolean): Int =
    if (hasConferenceableCall) capabilities or Call.Details.CAPABILITY_MERGE_CONFERENCE
    else capabilities

internal fun caller(
    voicemailName: String?,
    contactName: String?,
    networkName: String?,
    number: CallerNumber?,
    numberPresentation: Int,
): Caller =
    when {
        !voicemailName.isNullOrBlank() -> Caller.Voicemail(voicemailName)
        numberPresentation == TelecomManager.PRESENTATION_RESTRICTED -> Caller.Private
        numberPresentation == TelecomManager.PRESENTATION_PAYPHONE -> Caller.Payphone
        numberPresentation != TelecomManager.PRESENTATION_ALLOWED -> Caller.Unknown
        !contactName.isNullOrBlank() -> Caller.Contact(contactName, number)
        !networkName.isNullOrBlank() -> Caller.Named(networkName, number)
        number != null -> Caller.Number(number)
        else -> Caller.Unknown
    }

internal fun countryIso(network: String?, sim: String?, locale: String): String =
    listOf(network, sim).firstOrNull { !it.isNullOrBlank() }?.uppercase() ?: locale
