package io.github.octoclonius.libreauto.projection.audio

import android.util.Log
import io.github.octoclonius.libreauto.projection.channel.CarChannel
import io.github.octoclonius.libreauto.projection.channel.ChannelSender
import io.github.octoclonius.libreauto.protocol.ChannelMessage
import io.github.octoclonius.libreauto.protocol.media.AudioSink
import io.github.octoclonius.libreauto.protocol.media.MediaMessageType
import io.github.octoclonius.libreauto.protocol.media.MediaSetupStatus
import io.github.octoclonius.libreauto.protocol.media.audioSetupRequest
import io.github.octoclonius.libreauto.protocol.media.maxUnacked
import io.github.octoclonius.libreauto.protocol.media.parseMediaAck
import io.github.octoclonius.libreauto.protocol.media.parseMediaSetupResponse
import io.github.octoclonius.libreauto.protocol.media.preferredAudioConfig
import java.io.IOException
import java.net.ProtocolException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first

internal class AudioChannel(
    sender: ChannelSender,
    private val sink: AudioSink,
    private val onStreamStartedOrStopped: () -> Unit,
    private val onFailed: (IOException) -> Unit,
) : CarChannel(sender, "audio") {

    companion object {
        private const val TAG = "AudioChannel"
    }

    private val audio = DivertedAudio.entries.first { it.audioType == sink.audioType }
    private val state = MutableStateFlow<AudioChannelState>(AudioChannelState.SettingUp)

    suspend fun awaitStream(): AudioStream? =
        (state.first { it != AudioChannelState.SettingUp } as? AudioChannelState.Ready)?.stream

    override fun onOpened() {
        sender.send(MediaMessageType.SETUP_REQUEST, audioSetupRequest(sink.codec))
        Log.i(
            TAG,
            "Requested the setup of $audio audio on channel $channel in ${sink.codec}",
        )
    }

    override fun onRefused() {
        state.value = AudioChannelState.Unusable
    }

    override fun handle(message: ChannelMessage): Boolean {
        val current = state.value
        when {
            current == AudioChannelState.SettingUp &&
                message.type == MediaMessageType.SETUP_RESPONSE -> onSetupResponse(message)
            current is AudioChannelState.Ready && message.type == MediaMessageType.ACK -> {
                val ack = parseMediaAck(message.body)
                current.stream.onAck(ack.session, ack.count)
            }
            else -> return false
        }
        return true
    }

    private fun onSetupResponse(message: ChannelMessage) {
        val response = parseMediaSetupResponse(message.body)
        Log.i(
            TAG,
            "The car answered the setup of the audio channel $channel: status ${response.status}, " +
                "up to ${response.max_unacked} unacked frames, configs ${response.config_indexes}",
        )
        if (response.status == MediaSetupStatus.WAIT) return
        if (response.status != MediaSetupStatus.READY) {
            throw ProtocolException(
                "The car refused to set up the audio channel $channel: status ${response.status}"
            )
        }
        val maxUnacked = maxUnacked(response)
        val config = preferredAudioConfig(sink.configs, response.config_indexes)
        if (config == null) {
            Log.w(
                TAG,
                "The car accepted none of the audio configs LibreAuto can send in ${sink.codec} on " +
                    "channel $channel: accepted ${response.config_indexes}, offered " +
                    "${sink.configs.map { it.index }}",
            )
            state.value = AudioChannelState.Unusable
            return
        }
        state.value =
            AudioChannelState.Ready(
                AudioStream(
                    channel,
                    audio,
                    sink.codec,
                    config,
                    maxUnacked,
                    sender::send,
                    onStreamStartedOrStopped,
                    onFailed,
                )
            )
    }
}

private sealed interface AudioChannelState {

    data object SettingUp : AudioChannelState

    data object Unusable : AudioChannelState

    class Ready(val stream: AudioStream) : AudioChannelState
}
