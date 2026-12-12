package io.github.octoclonius.libreauto.systemui.rail

import io.github.octoclonius.libreauto.systemui.calls.CallStatus
import io.github.octoclonius.libreauto.systemui.calls.PhoneCall

internal fun isCallUnderWay(calls: List<PhoneCall>): Boolean = calls.any {
    it.status != CallStatus.Ringing && it.status.isLive
}
