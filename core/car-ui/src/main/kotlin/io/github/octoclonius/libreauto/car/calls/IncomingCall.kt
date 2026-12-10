package io.github.octoclonius.libreauto.car.calls

internal fun incomingCall(calls: List<PhoneCall>, hiddenIds: Set<Int>): PhoneCall? =
    calls.firstOrNull {
        it.status == CallStatus.Ringing && it.id !in hiddenIds
    }
