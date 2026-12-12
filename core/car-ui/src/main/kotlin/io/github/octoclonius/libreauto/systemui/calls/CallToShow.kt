package io.github.octoclonius.libreauto.systemui.calls

private val CALL_TO_SHOW_ORDER =
    listOf(CallStatus.Ringing, CallStatus.Dialing, CallStatus.Active, CallStatus.Holding)

internal fun callToShow(calls: List<PhoneCall>): PhoneCall? =
    CALL_TO_SHOW_ORDER.firstNotNullOfOrNull { status ->
        calls.firstOrNull { it.status == status }
    }

internal fun listedCall(calls: List<PhoneCall>, popUpCall: PhoneCall?): PhoneCall? =
    callToShow(calls)?.takeUnless { it.id == popUpCall?.id }
