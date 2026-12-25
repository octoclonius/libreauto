package io.github.octoclonius.libreauto.projection.audio

import android.content.Context
import android.media.AudioManager
import android.os.Process
import android.util.Log
import io.github.octoclonius.libreauto.privileged.api.AudioFocusHolder
import io.github.octoclonius.libreauto.privileged.api.AudioPlayer
import io.github.octoclonius.libreauto.projection.calls.PhoneCalls
import io.github.octoclonius.libreauto.projection.channel.CarChannel
import io.github.octoclonius.libreauto.projection.channel.CarLink
import io.github.octoclonius.libreauto.projection.channel.ChannelSender
import io.github.octoclonius.libreauto.projection.closeAll
import io.github.octoclonius.libreauto.projection.media.MediaResumption
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.protocol.ChannelMessage
import io.github.octoclonius.libreauto.protocol.SendPriority
import io.github.octoclonius.libreauto.protocol.control.ControlMessageType
import io.github.octoclonius.libreauto.protocol.control.audioFocusRequest
import io.github.octoclonius.libreauto.protocol.control.parseAudioFocusNotification
import io.github.octoclonius.libreauto.protocol.media.AudioSink
import io.github.octoclonius.libreauto.protocol.media.AudioSource
import io.github.octoclonius.libreauto.protocol.media.AudioType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal class CarAudio(
    context: Context,
    link: CarLink,
    sinks: List<AudioSink>,
    source: AudioSource?,
    private val control: ChannelSender,
    private val calls: PhoneCalls,
    private val privileged: PrivilegedServiceConnection,
    private val mediaResumption: MediaResumption,
    private val scope: CoroutineScope,
) {

    companion object {
        private const val TAG = "CarAudio"
        private const val BECOMING_NOISY_DELAY_MILLIS = 1_000L
    }

    private val negotiation = FocusNegotiation()
    private val androidFocus = AndroidAudioFocus(context)
    private val outputs = sinks.map {
        AudioChannel(link.sender(it.channel, SendPriority.Audio), it, ::onStreamStartedOrStopped)
    }
    private val microphone = source?.let {
        MicrophoneChannel(link.sender(it.channel, SendPriority.Default), it.config)
    }
    val channels: List<CarChannel> = outputs + listOfNotNull(microphone)

    private var streams: List<AudioStream> = emptyList()
    private var isMediaDiverted = false
    private var isMediaWaiting = false
    private var isResumeOwed = false
    private var isClosing = false
    private val divertingJob = scope.launch { divert() }

    init {
        scope.launch { calls.isInCall.collect(::onCall) }
    }

    fun onFocusNotification(message: ChannelMessage) {
        val notification = parseAudioFocusNotification(message.body)
        val state = notification.state ?: return
        val isUnsolicited = notification.unsolicited == true
        Log.i(TAG, "Car audio focus $state, unsolicited $isUnsolicited")
        act(negotiation.onCarFocus(state, isUnsolicited))
        allowStreams()
        act(negotiation.onIdle(isIdle()))
    }

    suspend fun close() {
        if (isClosing) return
        if (pauseMedia()) delay(BECOMING_NOISY_DELAY_MILLIS)
        closeAll(TAG) {
            step("Stopping the diverted audio") { divertingJob.cancelAndJoin() }
            step("Abandoning Android audio focus") { androidFocus.abandon() }
        }
    }

    private suspend fun divert() {
        streams = outputs.mapNotNull { it.awaitStream() }
        allowStreams()
        val microphone = microphone?.takeIf { it.awaitOpen() }
        if (streams.isEmpty()) {
            Log.w(TAG, "No audio channel of the car is usable; audio stays on the phone")
        }
        if (microphone == null) Log.i(TAG, "Recordings keep the phone's microphone")
        if (streams.isEmpty() && microphone == null) return
        PrivilegedAudio(privileged, streams, microphone, scope, ::onDiverted, ::onActivity).run()
    }

    private fun onCall(isInCall: Boolean) {
        Log.i(TAG, if (isInCall) "In a call" else "Not in a call")
        act(negotiation.onCall(isInCall))
    }

    private fun pauseMedia(): Boolean {
        isClosing = true
        if (!isMediaDiverted) return false
        if (!isResumeOwed) {
            mediaResumption.forget()
            return false
        }
        if (isMediaWaiting) androidFocus.request(AudioManager.AUDIOFOCUS_GAIN)
        mediaResumption.pause()
        return true
    }

    private fun onDiverted() {
        isMediaDiverted = streams.any { it.audioType == AudioType.MEDIA }
        if (isMediaDiverted && !isClosing) mediaResumption.resume()
    }

    private fun onActivity(players: List<AudioPlayer>, focusHolders: List<AudioFocusHolder>) {
        val divertedPlayers = players.filter { isDiverted(it.usage) }
        val divertedHolders = focusHolders.filter {
            isCountedFocus(it, Process.myUid(), ::isDiverted)
        }
        isMediaWaiting = isMediaWaiting(divertedHolders)
        isResumeOwed = isMediaPlaying(divertedPlayers) || isResumeOwed && isMediaWaiting
        for (stream in streams) {
            stream.setActive(divertedPlayers.any { it.usage in stream.usages })
        }
        act(negotiation.onIdle(isIdle()))
        act(negotiation.onActivity(divertedPlayers, divertedHolders))
    }

    private fun onStreamStartedOrStopped() {
        scope.launch { act(negotiation.onIdle(isIdle())) }
    }

    private fun allowStreams() {
        for (stream in streams) {
            stream.setAllowed(isStreamAllowed(stream.audioType, negotiation.carState))
        }
    }

    private fun isDiverted(usage: Int): Boolean = streams.any { usage in it.usages }

    private fun isIdle(): Boolean = streams.all(AudioStream::isIdle)

    private fun act(actions: List<FocusNegotiation.Action>) {
        if (isClosing) return
        for (action in actions) {
            when (action) {
                is FocusNegotiation.Action.RequestCarFocus -> {
                    Log.i(TAG, "Requesting car audio focus ${action.type}")
                    control.send(
                        ControlMessageType.AUDIO_FOCUS_REQUEST,
                        audioFocusRequest(action.type),
                    )
                }
                is FocusNegotiation.Action.RequestAndroidFocus -> androidFocus.request(action.gain)
                FocusNegotiation.Action.AbandonAndroidFocus -> androidFocus.abandon()
            }
        }
    }
}
