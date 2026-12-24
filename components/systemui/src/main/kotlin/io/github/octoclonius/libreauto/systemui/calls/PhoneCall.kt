package io.github.octoclonius.libreauto.systemui.calls

import android.net.Uri
import android.os.UserHandle

internal enum class CallStatus {
    Ringing,
    Dialing,
    Active,
    Holding,
    Disconnecting,
    Disconnected;

    val isLive: Boolean
        get() = this != Disconnecting && this != Disconnected
}

internal data class CallerNumber(val number: String, val formatted: String, val countryIso: String)

internal sealed interface Caller {
    data class Contact(val name: String, val number: CallerNumber?) : Caller

    data class Named(val name: String, val number: CallerNumber?) : Caller

    data class Number(val number: CallerNumber) : Caller

    data class Voicemail(val name: String) : Caller

    data object Private : Caller

    data object Payphone : Caller

    data object Unknown : Caller
}

internal data class CallingApp(
    val packageName: String,
    val user: UserHandle,
    val isSelfManaged: Boolean,
)

internal data class PhoneCall(
    val id: Int,
    val status: CallStatus,
    val connectTimeMillis: Long,
    val caller: Caller,
    val photo: Uri?,
    val app: CallingApp?,
    val capabilities: Int,
    val disconnectLabel: String?,
)
