package io.github.octoclonius.libreauto.telecom

import android.telecom.Call

val ONGOING_CALL_STATES =
    listOf(Call.STATE_ACTIVE, Call.STATE_DIALING, Call.STATE_PULLING_CALL, Call.STATE_HOLDING)

fun isRinging(state: Int): Boolean =
    state == Call.STATE_RINGING || state == Call.STATE_SIMULATED_RINGING

fun isInCall(state: Int): Boolean = isRinging(state) || state in ONGOING_CALL_STATES
