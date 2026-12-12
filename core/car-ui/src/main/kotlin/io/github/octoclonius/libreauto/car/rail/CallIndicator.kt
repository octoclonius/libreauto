package io.github.octoclonius.libreauto.car.rail

import io.github.octoclonius.libreauto.car.calls.CallStatus
import io.github.octoclonius.libreauto.car.calls.PhoneCall

internal fun isCallUnderWay(calls: List<PhoneCall>): Boolean = calls.any {
    it.status != CallStatus.Ringing && it.status.isLive
}
