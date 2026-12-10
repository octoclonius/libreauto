package io.github.octoclonius.libreauto.projection.calls

import android.telecom.Call
import android.telecom.VideoProfile
import android.util.Log
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.privileged.call
import io.github.octoclonius.libreauto.telecom.ONGOING_CALL_STATES
import io.github.octoclonius.libreauto.telecom.isInCall
import io.github.octoclonius.libreauto.telecom.isRinging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PhoneCalls(
    private val appPackage: String,
    private val privileged: PrivilegedServiceConnection,
    private val externalScope: CoroutineScope,
) {

    private companion object {
        const val TAG = "PhoneCalls"
    }

    private val calls = LinkedHashSet<Call>()

    private val _isInCall = MutableStateFlow(false)
    val isInCall: StateFlow<Boolean> = _isInCall.asStateFlow()

    fun start() {
        externalScope.launch(Dispatchers.IO) {
            privileged.service.collect { service ->
                service?.call("allow the phone's calls") { it.allowCallAccess(appPackage) }
            }
        }
    }

    fun acceptRingingCall() {
        externalScope.launch {
            val ringing = topLevelCall(::ringingCallIndex)
            if (ringing == null) {
                Log.i(TAG, "No ringing call to answer")
                return@launch
            }
            Log.i(TAG, "Asking Telecom to answer the ringing call")
            ringing.answer(VideoProfile.STATE_AUDIO_ONLY)
        }
    }

    fun endCall() {
        externalScope.launch {
            val ringing = topLevelCall(::ringingCallIndex)
            if (ringing != null) {
                Log.i(TAG, "Asking Telecom to reject the ringing call")
                ringing.reject(false, null)
                return@launch
            }
            val ongoing = topLevelCall(::ongoingCallIndex)
            if (ongoing == null) {
                Log.i(TAG, "No call to end")
                return@launch
            }
            Log.i(TAG, "Asking Telecom to disconnect the call")
            ongoing.disconnect()
        }
    }

    internal fun onCallAdded(call: Call) {
        calls += call
        publish()
    }

    internal fun onCallRemoved(call: Call) {
        calls -= call
        publish()
    }

    internal fun onCallChanged() {
        publish()
    }

    internal fun onUnbound() {
        calls.clear()
        publish()
    }

    private fun topLevelCall(pick: (List<Int>) -> Int?): Call? {
        val topLevel = calls.filter { it.parent == null }
        return pick(topLevel.map { it.details.state })?.let { topLevel[it] }
    }

    private fun publish() {
        val isInCall = calls.any { it.parent == null && isInCall(it.details.state) }
        if (isInCall == _isInCall.value) return
        Log.i(TAG, if (isInCall) "In a call" else "No longer in a call")
        _isInCall.value = isInCall
    }
}

internal fun ringingCallIndex(states: List<Int>): Int? =
    states.indexOfFirst(::isRinging).takeIf { it >= 0 }

internal fun ongoingCallIndex(states: List<Int>): Int? =
    ONGOING_CALL_STATES.firstNotNullOfOrNull { state ->
        states.indexOf(state).takeIf { it >= 0 }
    }
