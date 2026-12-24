package io.github.octoclonius.libreauto.systemui

import io.github.octoclonius.libreauto.systemui.calls.CallStatus
import io.github.octoclonius.libreauto.systemui.calls.Caller
import io.github.octoclonius.libreauto.systemui.calls.PhoneCall

internal fun call(id: Int, status: CallStatus, capabilities: Int = 0) =
    PhoneCall(id, status, 0, Caller.Unknown, null, null, capabilities, null)
