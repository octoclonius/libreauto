package io.github.octoclonius.libreauto.projection.audio

import android.os.ParcelFileDescriptor
import android.system.ErrnoException
import android.system.Os
import android.system.OsConstants
import android.util.Log
import io.github.octoclonius.libreauto.projection.channel.CarChannel
import io.github.octoclonius.libreauto.projection.channel.ChannelSender
import io.github.octoclonius.libreauto.protocol.ChannelMessage
import io.github.octoclonius.libreauto.protocol.MessageStatus
import io.github.octoclonius.libreauto.protocol.media.MediaMessageType
import io.github.octoclonius.libreauto.protocol.media.PcmConfig
import io.github.octoclonius.libreauto.protocol.media.mediaAck
import io.github.octoclonius.libreauto.protocol.media.mediaDataPayload
import io.github.octoclonius.libreauto.protocol.media.microphoneRequest
import io.github.octoclonius.libreauto.protocol.media.parseMicrophoneResponse

internal class MicrophoneChannel(
    sender: ChannelSender,
    val config: PcmConfig,
    private val onSettled: () -> Unit,
) : CarChannel(sender, "microphone") {

    companion object {
        private const val TAG = "MicrophoneChannel"
        private const val MAX_UNACKED = 2
        private const val PIPE_ATOMIC_BYTES = 4096
    }

    private var isMicrophoneOpen = false
    private var session = 0
    private var droppedBytes = 0L
    private var output: ParcelFileDescriptor? = null

    override fun onOpened() {
        onSettled()
    }

    override fun onRefused() {
        onSettled()
    }

    override fun handle(message: ChannelMessage): Boolean {
        when (message.type) {
            MediaMessageType.MICROPHONE_RESPONSE -> onMicrophoneResponse(message)
            MediaMessageType.DATA -> onData(message)
            else -> return false
        }
        return true
    }

    fun inject(pipe: ParcelFileDescriptor) {
        Os.fcntlInt(pipe.fileDescriptor, OsConstants.F_SETFL, OsConstants.O_NONBLOCK)
        val previous = output
        output = pipe
        previous?.close()
    }

    fun setRecording(isRecording: Boolean) {
        if (!isOpen || isMicrophoneOpen == isRecording) return
        isMicrophoneOpen = isRecording
        val dropped = droppedBytes
        droppedBytes = 0
        sender.send(
            MediaMessageType.MICROPHONE_REQUEST,
            microphoneRequest(isRecording, MAX_UNACKED),
        )
        if (isRecording) {
            Log.i(TAG, "Opening the car's microphone for a recording")
        } else {
            Log.i(TAG, "Closing the car's microphone, $dropped bytes dropped while it was open")
        }
    }

    override fun close() {
        isMicrophoneOpen = false
        val closed = output
        output = null
        closed?.close()
    }

    private fun onMicrophoneResponse(message: ChannelMessage) {
        val response = parseMicrophoneResponse(message.body)
        session = response.session ?: 0
        if (response.status == MessageStatus.SUCCESS) {
            Log.i(TAG, "The car accepted the microphone request, session ${response.session}")
        } else if (isMicrophoneOpen) {
            Log.w(
                TAG,
                "The car refused to open its microphone: status ${response.status}; " +
                    "recordings keep the phone's microphone",
            )
        } else {
            Log.i(TAG, "The car answered closing its microphone with status ${response.status}")
        }
    }

    private fun onData(message: ChannelMessage) {
        val pcm = mediaDataPayload(message.body)
        val out = output.takeIf { isMicrophoneOpen }
        sender.send(MediaMessageType.ACK, mediaAck(session, 1))
        if (out != null) write(out, pcm)
    }

    private fun write(out: ParcelFileDescriptor, pcm: ByteArray) {
        var offset = 0
        try {
            while (offset < pcm.size) {
                val count = minOf(pcm.size - offset, PIPE_ATOMIC_BYTES)
                offset += Os.write(out.fileDescriptor, pcm, offset, count)
            }
        } catch (e: ErrnoException) {
            if (e.errno == OsConstants.EAGAIN) {
                droppedBytes += pcm.size - offset
                return
            }
            Log.w(TAG, "Nothing injects the car's microphone anymore", e)
            if (output === out) {
                output = null
                out.close()
            }
        }
    }
}
