package io.github.octoclonius.libreauto.projection.channel

import android.util.Log
import io.github.octoclonius.libreauto.protocol.ChannelMessage
import io.github.octoclonius.libreauto.protocol.MessageStatus
import io.github.octoclonius.libreauto.protocol.control.parseChannelOpenResponse
import java.io.Closeable

internal abstract class CarChannel(protected val sender: ChannelSender, private val name: String) :
    Closeable {

    companion object {
        private const val TAG = "CarChannel"
    }

    val channel: Int
        get() = sender.channel

    fun open() {
        Log.i(TAG, "Opening the $name channel $channel")
        sender.sendOpenRequest()
    }

    abstract fun onMessage(message: ChannelMessage): Boolean

    override fun close() {}

    protected fun isOpenedBy(message: ChannelMessage): Boolean {
        val status = parseChannelOpenResponse(message.body)
        if (status != MessageStatus.SUCCESS) {
            Log.w(TAG, "The car refused the $name channel $channel: status $status")
            return false
        }
        Log.i(TAG, "The car opened the $name channel $channel")
        return true
    }
}

internal fun logUnhandled(tag: String, message: ChannelMessage) {
    Log.i(tag, "Ignored message 0x%04x on channel %d".format(message.type, message.channel))
}
