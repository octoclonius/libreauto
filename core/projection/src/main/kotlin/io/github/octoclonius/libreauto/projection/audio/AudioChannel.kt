package io.github.octoclonius.libreauto.projection.audio

import android.util.Log
import io.github.octoclonius.libreauto.projection.channel.CarChannel
import io.github.octoclonius.libreauto.projection.channel.ChannelSender
import io.github.octoclonius.libreauto.protocol.ChannelMessage
import io.github.octoclonius.libreauto.protocol.control.ControlMessageType
import io.github.octoclonius.libreauto.protocol.media.AudioCodec
import io.github.octoclonius.libreauto.protocol.media.MediaMessageType
import io.github.octoclonius.libreauto.protocol.media.MediaSetupStatus
import io.github.octoclonius.libreauto.protocol.media.PcmConfig
import io.github.octoclonius.libreauto.protocol.media.audioSetupRequest
import io.github.octoclonius.libreauto.protocol.media.maxUnacked
import io.github.octoclonius.libreauto.protocol.media.parseMediaAck
import io.github.octoclonius.libreauto.protocol.media.parseMediaSetupResponse
import io.github.octoclonius.libreauto.protocol.media.preferredAudioConfig
import java.net.ProtocolException

internal class AudioChannel(
    val audioType: Int,
    sender: ChannelSender,
    private val codec: AudioCodec,
    private val configs: List<PcmConfig>,
    private val onSettled: () -> Unit,
    private val onStreamStartedOrStopped: () -> Unit,
) : CarChannel(sender, "audio") {

    companion object {
        private const val TAG = "AudioChannel"
    }

    private var state: AudioChannelState? = AudioChannelState.Opening

    val usages: IntArray = checkNotNull(divertedUsages(audioType)) { "No usages for $audioType" }

    private val frameSamples =
        checkNotNull(audioFrameSamples(audioType)) { "No frame size for $audioType" }

    val ready: AudioChannelState.Ready?
        get() = state as? AudioChannelState.Ready

    val isSettled: Boolean
        get() = state == null || state is AudioChannelState.Ready

    override fun onMessage(message: ChannelMessage): Boolean {
        val current = state
        when {
            current == AudioChannelState.Opening &&
                message.type == ControlMessageType.CHANNEL_OPEN_RESPONSE ->
                if (isOpenedBy(message)) {
                    sender.send(MediaMessageType.SETUP_REQUEST, audioSetupRequest(codec))
                    Log.i(
                        TAG,
                        "Requested the setup of audio type $audioType on channel $channel in $codec",
                    )
                    state = AudioChannelState.SettingUp
                } else {
                    settleUnusable()
                }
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

    override fun close() {
        (state as? AudioChannelState.Ready)?.stream?.close()
        state = null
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
        val config = preferredAudioConfig(configs, response.config_indexes)
        if (config == null) {
            Log.w(
                TAG,
                "The car accepted none of the audio configs LibreAuto can send in $codec on " +
                    "channel $channel: accepted ${response.config_indexes}, offered " +
                    "${configs.map { it.index }}",
            )
            settleUnusable()
            return
        }
        state =
            AudioChannelState.Ready(
                config,
                AudioStream(
                    channel,
                    codec,
                    config,
                    frameSamples,
                    maxUnacked,
                    sender::send,
                    onStreamStartedOrStopped,
                ),
            )
        onSettled()
    }

    private fun settleUnusable() {
        state = null
        onSettled()
    }
}

internal sealed interface AudioChannelState {

    data object Opening : AudioChannelState

    data object SettingUp : AudioChannelState

    data class Ready(val config: PcmConfig, val stream: AudioStream) : AudioChannelState
}
