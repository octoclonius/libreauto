package io.github.octoclonius.libreauto.projection.calls

import android.content.Context
import android.telecom.Call
import android.telecom.VideoProfile
import android.util.Log
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.privileged.call
import io.github.octoclonius.libreauto.telecom.DoNotDisturbCalls
import io.github.octoclonius.libreauto.telecom.ONGOING_CALL_STATES
import io.github.octoclonius.libreauto.telecom.isInCall
import io.github.octoclonius.libreauto.telecom.isRinging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PhoneCalls(
    context: Context,
    private val privileged: PrivilegedServiceConnection,
    private val externalScope: CoroutineScope,
) {

    companion object {
        private const val TAG = "PhoneCalls"
    }

    private val appPackage = context.packageName
    private val telecomCalls = LinkedHashSet<Call>()
    private val doNotDisturb = DoNotDisturbCalls(context, TAG)

    private val _isInCall = MutableStateFlow(false)
    val isInCall: StateFlow<Boolean> = _isInCall.asStateFlow()

    @Volatile private var calls: List<PhoneCall> = emptyList()
    @Volatile private var isMuted = false

    private val _statusChanges =
        MutableSharedFlow<PhoneCallsSnapshot>(extraBufferCapacity = Channel.UNLIMITED)
    internal val statusChanges: SharedFlow<PhoneCallsSnapshot> = _statusChanges.asSharedFlow()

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
        telecomCalls += call
        doNotDisturb.onCallAdded(call)
        publish()
        reportStatusChange(isHidden(call))
    }

    internal fun onCallRemoved(call: Call) {
        val isHidden = isHidden(call)
        telecomCalls -= call
        publish()
        reportStatusChange(isHidden)
    }

    internal fun onStateChanged(call: Call) {
        publish()
        reportStatusChange(isHidden(call))
    }

    internal fun onCallChanged() {
        publish()
    }

    internal fun onMuteChanged(isMuted: Boolean) {
        if (isMuted == this.isMuted) return
        this.isMuted = isMuted
        reportAgain()
    }

    internal fun onUnbound() {
        telecomCalls.clear()
        isMuted = false
        publish()
    }

    internal fun reportAgain() {
        externalScope.launch { if (calls.isNotEmpty()) _statusChanges.tryEmit(snapshot()) }
    }

    internal fun snapshot(): PhoneCallsSnapshot =
        PhoneCallsSnapshot(calls, isMuted, System.currentTimeMillis())

    private fun topLevelCall(pick: (List<Int>) -> Int?): Call? {
        val topLevel = telecomCalls.filter { it.parent == null }
        return pick(topLevel.map { it.details.state })?.let { topLevel[it] }
    }

    private fun reportStatusChange(isHidden: Boolean) {
        if (!isHidden) _statusChanges.tryEmit(snapshot())
    }

    private fun isHidden(call: Call): Boolean = doNotDisturb.isHidden(call, telecomCalls, "a call")

    private fun publish() {
        doNotDisturb.retainAll(telecomCalls)
        calls = telecomCalls.filterNot(::isHidden).map(::phoneCall)
        val isInCall = telecomCalls.any { it.parent == null && isInCall(it.details.state) }
        if (isInCall == _isInCall.value) return
        Log.i(TAG, if (isInCall) "In a call" else "No longer in a call")
        _isInCall.value = isInCall
    }

    private fun phoneCall(call: Call): PhoneCall {
        val details = call.details
        return PhoneCall(
            details.state,
            isConferenced = call.parent != null,
            isConference = call.children.isNotEmpty(),
            isSelfManaged = details.hasProperty(Call.Details.PROPERTY_SELF_MANAGED),
            details.connectTimeMillis,
            number = (details.gatewayInfo?.originalAddress ?: details.handle)?.schemeSpecificPart,
            networkName = details.callerDisplayName,
        )
    }
}

internal fun ringingCallIndex(states: List<Int>): Int? =
    states.indexOfFirst(::isRinging).takeIf { it >= 0 }

internal fun ongoingCallIndex(states: List<Int>): Int? =
    ONGOING_CALL_STATES.firstNotNullOfOrNull { state ->
        states.indexOf(state).takeIf { it >= 0 }
    }
