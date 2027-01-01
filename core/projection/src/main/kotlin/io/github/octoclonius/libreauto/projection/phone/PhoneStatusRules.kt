package io.github.octoclonius.libreauto.projection.phone

import android.telecom.Call
import io.github.octoclonius.libreauto.projection.calls.PhoneCall
import io.github.octoclonius.libreauto.protocol.phone.PhoneStatusState
import kotlin.math.absoluteValue

private const val COUNTRY_ISO_LENGTH = 2
private const val FALLBACK_COUNTRY_ISO = "US"

private val IN_CALL_STATES =
    listOf(
        Call.STATE_NEW,
        Call.STATE_DIALING,
        Call.STATE_ACTIVE,
        Call.STATE_SELECT_PHONE_ACCOUNT,
        Call.STATE_CONNECTING,
    )

private val ENDING_STATES = listOf(Call.STATE_DISCONNECTED, Call.STATE_DISCONNECTING)

internal sealed interface PhotoSource {
    data class Contact(val photoUri: String) : PhotoSource

    data class LetterTile(val name: String, val lookupKey: String) : PhotoSource
}

internal class Caller(
    val formattedNumber: String,
    val callerId: String,
    val numberType: String,
    val photoSource: PhotoSource,
)

internal fun phoneState(state: Int, isConferenced: Boolean, isMuted: Boolean): Int =
    when {
        isConferenced -> PhoneStatusState.CONFERENCED
        state == Call.STATE_RINGING -> PhoneStatusState.INCOMING
        state == Call.STATE_HOLDING -> PhoneStatusState.ON_HOLD
        state in IN_CALL_STATES -> if (isMuted) PhoneStatusState.MUTED else PhoneStatusState.IN_CALL
        state in ENDING_STATES -> PhoneStatusState.INACTIVE
        else -> PhoneStatusState.UNKNOWN
    }

internal fun callerId(call: PhoneCall, conference: String, callerText: () -> String): String =
    when {
        call.isConference -> conference
        call.isSelfManaged && !call.networkName.isNullOrEmpty() -> call.networkName
        else -> callerText()
    }

internal fun callerText(
    networkName: String?,
    number: String,
    voicemail: String,
    isVoicemail: (String) -> Boolean,
    contactName: (String) -> String?,
    formatted: (String) -> String,
): String {
    val name = if (isVoicemail(number)) voicemail else contactName(number)
    return when {
        !name.isNullOrEmpty() -> name
        !networkName.isNullOrEmpty() -> networkName
        else -> formatted(number)
    }
}

internal fun formattingCountryIso(simCountryIso: String?, localeCountry: String?): String {
    val country =
        listOf(simCountryIso, localeCountry).firstOrNull { it?.length == COUNTRY_ISO_LENGTH }
    return (country ?: FALLBACK_COUNTRY_ISO).uppercase()
}

internal fun photoSource(
    formattedNumber: String,
    callerId: String,
    unknown: String,
    contactPhoto: (String) -> PhotoSource?,
): PhotoSource {
    val contact = if (formattedNumber.isEmpty()) null else contactPhoto(formattedNumber)
    return contact ?: PhotoSource.LetterTile(callerId, formattedNumber.ifEmpty { unknown })
}

internal fun letterTileColor(lookupKey: String, colors: IntArray, defaultColor: Int): Int =
    colors.getOrElse(lookupKey.hashCode().absoluteValue % colors.size) { defaultColor }

internal fun letterTileLetter(name: String): Char? =
    name.firstOrNull()?.takeIf { it in 'A'..'Z' || it in 'a'..'z' }?.uppercaseChar()
