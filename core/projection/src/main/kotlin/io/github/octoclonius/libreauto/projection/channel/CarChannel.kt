package io.github.octoclonius.libreauto.projection.channel

import android.util.Log
import io.github.octoclonius.libreauto.protocol.ChannelMessage
import io.github.octoclonius.libreauto.protocol.MessageStatus
import io.github.octoclonius.libreauto.protocol.control.ControlMessageType
import io.github.octoclonius.libreauto.protocol.control.parseChannelOpenResponse
import java.io.Closeable

internal abstract class CarChannel(protected val sender: ChannelSender, private val name: String) :
    Closeable {

    companion object {
        private const val TAG = "CarChannel"
    }

    val channel: Int
        get() = sender.channel

    var isOpening = true
        private set

    var isOpen = false
        private set

    fun open() {
        Log.i(TAG, "Opening the $name channel $channel")
        sender.sendOpenRequest()
    }

    fun onMessage(message: ChannelMessage): Boolean =
        when {
            isOpen -> handle(message)
            isOpening && message.type == ControlMessageType.CHANNEL_OPEN_RESPONSE -> {
                onOpenResponse(message)
                true
            }
            else -> false
        }

    protected abstract fun onOpened()

    protected open fun onRefused() {}

    protected open fun handle(message: ChannelMessage): Boolean = false

    override fun close() {}

    private fun onOpenResponse(message: ChannelMessage) {
        val status = parseChannelOpenResponse(message.body)
        isOpening = false
        isOpen = status == MessageStatus.SUCCESS
        if (isOpen) {
            Log.i(TAG, "The car opened the $name channel $channel")
            onOpened()
        } else {
            Log.w(TAG, "The car refused the $name channel $channel: status $status")
            onRefused()
        }
    }
}

internal fun logUnhandled(tag: String, message: ChannelMessage) {
    Log.i(tag, "Ignored message 0x%04x on channel %d".format(message.type, message.channel))
}
