package io.github.octoclonius.libreauto.privileged.audio

import android.content.Context
import android.media.AudioFocusInfo
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.AudioRecordingConfiguration
import android.os.Handler
import android.os.Looper
import io.github.octoclonius.libreauto.privileged.api.AudioFocusHolder
import io.github.octoclonius.libreauto.privileged.api.AudioPlayer
import io.github.octoclonius.libreauto.privileged.api.IAudioActivityListener
import io.github.octoclonius.libreauto.privileged.containedCall
import io.github.octoclonius.libreauto.privileged.listenerCall
import java.io.Closeable

internal class AudioActivityMonitor(
    context: Context,
    private val listener: IAudioActivityListener,
    looper: Looper,
) : Closeable {

    companion object {
        private const val TAG = "AudioActivityMonitor"
    }

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val handler = Handler(looper)
    private var focusStack: () -> List<AudioFocusInfo> = { emptyList() }
    private val callback =
        object : AudioManager.AudioPlaybackCallback() {
            override fun onPlaybackConfigChanged(configs: List<AudioPlaybackConfiguration>) {
                report()
            }
        }
    private val recordingCallback =
        object : AudioManager.AudioRecordingCallback() {
            override fun onRecordingConfigChanged(configs: List<AudioRecordingConfiguration>) {
                reportRecording()
            }
        }

    fun start(focusStack: () -> List<AudioFocusInfo>) {
        this.focusStack = focusStack
        audioManager.registerAudioPlaybackCallback(callback, handler)
        handler.post(::report)
        audioManager.registerAudioRecordingCallback(recordingCallback, handler)
        handler.post(::reportRecording)
    }

    fun onFocusChanged() {
        handler.post(::report)
    }

    override fun close() {
        audioManager.unregisterAudioPlaybackCallback(callback)
        audioManager.unregisterAudioRecordingCallback(recordingCallback)
    }

    private fun report() {
        containedCall(TAG, "Reporting the audio activity") { reportActivity() }
    }

    private fun reportActivity() {
        val players =
            audioManager.activePlaybackConfigurations
                .filter { it.playerState == AudioPlaybackConfiguration.PLAYER_STATE_STARTED }
                .map {
                    AudioPlayer(
                        it.playerInterfaceId,
                        it.clientUid,
                        it.audioAttributes.usage,
                    )
                }
        val focusHolders =
            focusStack().map {
                AudioFocusHolder(
                    it.clientId,
                    it.clientUid,
                    it.attributes.usage,
                    it.gainRequest,
                    it.lossReceived,
                )
            }
        listenerCall(TAG, "the audio activity") {
            listener.onAudioActivity(players.toTypedArray(), focusHolders.toTypedArray())
        }
    }

    private fun reportRecording() {
        containedCall(TAG, "Reporting the microphone activity") { reportMicrophone() }
    }

    private fun reportMicrophone() {
        val isRecording =
            audioManager.activeRecordingConfigurations.any {
                it.clientAudioSource in CarAudioPolicy.MICROPHONE_SOURCES && !it.isClientSilenced
            }
        listenerCall(TAG, "the microphone activity") { listener.onMicrophoneActivity(isRecording) }
    }
}
