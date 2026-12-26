package io.github.octoclonius.libreauto.projection.channel

import android.util.Log
import io.github.octoclonius.libreauto.protocol.ChannelMessage
import io.github.octoclonius.libreauto.protocol.MessageStatus
import io.github.octoclonius.libreauto.protocol.control.ControlMessageType
import io.github.octoclonius.libreauto.protocol.control.parseChannelOpenResponse
import java.io.Closeable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

internal abstract class CarChannel(protected val sender: ChannelSender, private val name: String) :
    Closeable {

    companion object {
        private const val TAG = "CarChannel"
    }

    private enum class State {
        Opening,
        Open,
        Refused,
    }

    private val state = MutableStateFlow(State.Opening)

    val channel: Int
        get() = sender.channel

    fun open() {
        Log.i(TAG, "Opening the $name channel $channel")
        sender.sendOpenRequest()
    }

    suspend fun awaitOpen(): Boolean = state.first { it != State.Opening } == State.Open

    fun onMessage(message: ChannelMessage): Boolean =
        when (state.value) {
            State.Opening -> onOpenResponse(message)
            State.Open -> handle(message)
            State.Refused -> false
        }

    protected open fun onOpened() {}

    protected open fun onRefused() {}

    protected open fun handle(message: ChannelMessage): Boolean = false

    override fun close() {}

    private fun onOpenResponse(message: ChannelMessage): Boolean {
        if (message.type != ControlMessageType.CHANNEL_OPEN_RESPONSE) return false
        val status = parseChannelOpenResponse(message.body)
        if (status == MessageStatus.SUCCESS) {
            Log.i(TAG, "The car opened the $name channel $channel")
            state.value = State.Open
            onOpened()
        } else {
            Log.w(TAG, "The car refused the $name channel $channel: status $status")
            state.value = State.Refused
            onRefused()
        }
        return true
    }
}

internal fun logUnhandled(tag: String, message: ChannelMessage) {
    Log.i(tag, "Ignored message 0x%04x on channel %d".format(message.type, message.channel))
}
