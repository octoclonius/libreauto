package io.github.octoclonius.libreauto.projection.calls

import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.util.Log
import io.github.octoclonius.libreauto.projection.projectionContainer

class CallService : InCallService() {

    companion object {
        private const val TAG = "CallService"
    }

    private val calls: PhoneCalls
        get() = projectionContainer.phoneCalls

    private val callback =
        object : Call.Callback() {
            override fun onStateChanged(call: Call, state: Int) {
                calls.onStateChanged(call)
            }

            override fun onDetailsChanged(call: Call, details: Call.Details) {
                calls.onCallChanged()
            }

            override fun onParentChanged(call: Call, parent: Call?) {
                calls.onCallChanged()
            }

            override fun onChildrenChanged(call: Call, children: List<Call>) {
                calls.onCallChanged()
            }
        }

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "Telecom bound the call service")
    }

    override fun onDestroy() {
        Log.i(TAG, "Telecom unbound the call service")
        calls.onUnbound()
        super.onDestroy()
    }

    override fun onCallAdded(call: Call) {
        call.registerCallback(callback)
        calls.onCallAdded(call)
    }

    override fun onCallRemoved(call: Call) {
        call.unregisterCallback(callback)
        calls.onCallRemoved(call)
    }

    @Suppress("OVERRIDE_DEPRECATION")
    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        calls.onMuteChanged(audioState.isMuted)
    }
}
