package io.github.octoclonius.libreauto.car

import io.github.octoclonius.libreauto.car.calls.CallStatus
import io.github.octoclonius.libreauto.car.calls.Caller
import io.github.octoclonius.libreauto.car.calls.PhoneCall

fun call(id: Int, status: CallStatus, capabilities: Int = 0) =
    PhoneCall(id, status, 0, Caller.Unknown, null, null, capabilities, null)
