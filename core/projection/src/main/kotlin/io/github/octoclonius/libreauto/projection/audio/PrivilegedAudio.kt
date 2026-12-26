package io.github.octoclonius.libreauto.projection.audio

import android.util.Log
import io.github.octoclonius.libreauto.privileged.api.AudioFocusHolder
import io.github.octoclonius.libreauto.privileged.api.AudioInput
import io.github.octoclonius.libreauto.privileged.api.AudioPlayer
import io.github.octoclonius.libreauto.privileged.api.IAudioActivityListener
import io.github.octoclonius.libreauto.privileged.api.IPrivilegedService
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.privileged.call
import kotlin.concurrent.thread
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class PrivilegedAudio(
    private val privileged: PrivilegedServiceConnection,
    private val streams: List<AudioStream>,
    private val microphone: MicrophoneChannel?,
    private val scope: CoroutineScope,
    private val onDiverted: () -> Unit,
    private val onActivity: (List<AudioPlayer>, List<AudioFocusHolder>) -> Unit,
) {

    companion object {
        private const val TAG = "PrivilegedAudio"
    }

    private val outputs = streams.map(AudioStream::output).toTypedArray()
    private val input = microphone?.config?.let { AudioInput(it.sampleRate, it.channelCount) }

    private val listener =
        object : IAudioActivityListener.Stub() {
            override fun onAudioActivity(
                players: Array<AudioPlayer>,
                focusHolders: Array<AudioFocusHolder>,
            ) {
                scope.launch { onActivity(players.toList(), focusHolders.toList()) }
            }

            override fun onMicrophoneActivity(isRecording: Boolean) {
                scope.launch { microphone?.setRecording(isRecording) }
            }
        }

    suspend fun run() {
        withContext(Dispatchers.IO) {
            privileged.whileRunning("audio for the car") { service ->
                try {
                    divert(service)
                } finally {
                    scope.launch {
                        onActivity(emptyList(), emptyList())
                        microphone?.setRecording(false)
                    }
                }
            }
        }
    }

    private suspend fun divert(service: IPrivilegedService) {
        val session =
            service.call("divert audio to the car") { it.startAudio(outputs, input, listener) }
                ?: return
        var readers = emptyList<Thread>()
        try {
            val (outputPipes, inputPipe) =
                session.call("take the car audio's pipes") { it.outputPipes to it.inputPipe }
                    ?: return
            Log.i(
                TAG,
                "The privileged service diverts ${outputs.size} outputs to the car" +
                    if (input != null) " and injects its microphone" else "",
            )
            readers =
                streams.zip(outputPipes) { stream, pipe ->
                    thread(isDaemon = true, name = "audio-stream") { stream.read(pipe) }
                }
            scope.launch {
                inputPipe?.let { microphone?.inject(it) }
                onDiverted()
            }
            awaitCancellation()
        } finally {
            session.call("stop the car audio") { it.stop() }
            readers.forEach(Thread::join)
        }
    }
}
