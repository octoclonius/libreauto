package io.github.octoclonius.libreauto.projection.phone

import android.content.Context
import android.util.Log
import io.github.octoclonius.libreauto.projection.calls.PhoneCalls
import io.github.octoclonius.libreauto.projection.calls.PhoneCallsSnapshot
import io.github.octoclonius.libreauto.projection.channel.CarChannel
import io.github.octoclonius.libreauto.projection.channel.ChannelSender
import io.github.octoclonius.libreauto.projection.channel.isChannelOpened
import io.github.octoclonius.libreauto.projection.permissions.PermissionsRepository
import io.github.octoclonius.libreauto.protocol.ChannelMessage
import io.github.octoclonius.libreauto.protocol.control.MessageType
import io.github.octoclonius.libreauto.protocol.phone.PhoneStatusMessageType
import io.github.octoclonius.libreauto.protocol.phone.phoneStatus
import io.github.octoclonius.libreauto.protocol.phone.phoneStatusCall
import io.github.octoclonius.libreauto.telecom.callDurationSeconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class PhoneStatusChannel(
    private val context: Context,
    private val sender: ChannelSender,
    private val calls: PhoneCalls,
    private val permissions: PermissionsRepository,
    private val scope: CoroutineScope,
) : CarChannel {

    private companion object {
        const val TAG = "PhoneStatusChannel"
    }

    private var callerDetails = CallerDetails(context)
    private val callerPhotos = CallerPhotos(context, scope, calls::reportAgain)
    private var reportJob: Job? = null

    override val channel: Int
        get() = sender.channel

    override fun open() {
        Log.i(TAG, "Opening the phone status channel $channel")
        sender.sendOpenRequest()
    }

    override fun onMessage(message: ChannelMessage): Boolean {
        if (message.type != MessageType.CHANNEL_OPEN_RESPONSE) return false
        if (isChannelOpened(TAG, message, "phone status") && reportJob == null) {
            reportJob = scope.launch {
                launch { followContacts() }
                calls.statusChanges.onSubscription { emit(calls.snapshot()) }.collect(::send)
            }
        }
        return true
    }

    override fun close() {
        reportJob?.cancel()
        reportJob = null
    }

    private suspend fun followContacts() {
        permissions.state.collectLatest { state ->
            onContactsChanged()
            if (state.isContactsAllowed) {
                contactChanges(context.contentResolver).collect { onContactsChanged() }
            }
        }
    }

    private fun onContactsChanged() {
        callerDetails = CallerDetails(context)
        callerPhotos.reload()
        calls.reportAgain()
    }

    private suspend fun send(snapshot: PhoneCallsSnapshot) {
        val calls = snapshot.calls
        val details = callerDetails
        val callers = withContext(Dispatchers.IO) { calls.map(details::caller) }
        val states = calls.map { phoneState(it.state, it.isConferenced, snapshot.isMuted) }
        val photos = callers.map { callerPhotos.photo(it.photoSource) }
        val statusCalls = calls.mapIndexed { index, call ->
            val caller = callers[index]
            phoneStatusCall(
                states[index],
                callDurationSeconds(call.connectTimeMillis, snapshot.timeMillis).toInt(),
                caller.formattedNumber,
                caller.callerId,
                caller.numberType,
                photos[index],
            )
        }
        sender.send(PhoneStatusMessageType.STATUS, phoneStatus(statusCalls))
        Log.i(
            TAG,
            "Sent the phone status: call states $states, photos ${photos.map { it != null }}",
        )
    }
}
