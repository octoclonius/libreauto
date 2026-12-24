package io.github.octoclonius.libreauto.systemui.calls

internal fun popUpCall(calls: List<PhoneCall>, hiddenIds: Set<Int>): PhoneCall? =
    calls.firstOrNull {
        it.status == CallStatus.Ringing && it.id !in hiddenIds
    }
