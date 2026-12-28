package io.github.octoclonius.libreauto.projection.audio

import android.os.ParcelFileDescriptor
import android.util.Log
import io.github.octoclonius.libreauto.privileged.api.AudioOutput
import io.github.octoclonius.libreauto.projection.media.mediaFailure
import io.github.octoclonius.libreauto.protocol.media.AudioCodec
import io.github.octoclonius.libreauto.protocol.media.MediaMessageType
import io.github.octoclonius.libreauto.protocol.media.PcmConfig
import io.github.octoclonius.libreauto.protocol.media.mediaData
import io.github.octoclonius.libreauto.protocol.media.mediaStart
import io.github.octoclonius.libreauto.protocol.media.pcmFrameBytes
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

internal class AudioStream(
    private val channel: Int,
    val audio: DivertedAudio,
    private val codec: AudioCodec,
    private val config: PcmConfig,
    private val maxUnacked: Int,
    private val send: (type: Int, body: ByteArray) -> Unit,
    private val onStartedOrStopped: () -> Unit,
    private val onFailed: (IOException) -> Unit,
) {

    companion object {
        private const val TAG = "AudioStream"
    }

    val output = AudioOutput(audio.usages, config.sampleRate, config.channelCount)

    private val frameNanos =
        TimeUnit.SECONDS.toNanos(audio.frameSamples.toLong()) / config.sampleRate

    private val lock = ReentrantLock()
    private val acked = lock.newCondition()
    private var isActive = false
    private var isAllowed = false
    private var isStarted = false
    private var session = 0
    private var isCodecConfigSent = false
    private var unacked = 0
    private var carQueueEndNanos = 0L
    private var hasSentFrame = false
    private var hasWorked = false

    val isIdle: Boolean
        get() = lock.withLock { !isStarted }

    fun read(pipe: ParcelFileDescriptor) {
        ParcelFileDescriptor.AutoCloseInputStream(pipe).use(::readFrames)
    }

    fun setActive(isActive: Boolean) {
        lock.withLock { this.isActive = isActive }
    }

    fun setAllowed(isAllowed: Boolean) {
        lock.withLock { this.isAllowed = isAllowed }
        if (!isAllowed) stop()
    }

    fun onAck(ackedSession: Int?, count: Int) {
        lock.withLock {
            if (ackedSession != null && ackedSession != session) return
            unacked -= minOf(count, unacked)
            acked.signalAll()
        }
    }

    private fun readFrames(input: InputStream) {
        while (true) {
            hasSentFrame = false
            try {
                createEncoder().use { copyFrames(input, it) }
                return
            } catch (e: Exception) {
                if (!hasSentFrame) {
                    onFailed(mediaFailure(channel, hasWorked, e))
                    return
                }
                Log.w(TAG, "Restarting the encoder of channel $channel", e)
            } finally {
                stop()
            }
        }
    }

    private fun copyFrames(input: InputStream, encoder: AacEncoder?) {
        val frameBytes = pcmFrameBytes(config, audio.frameSamples)
        while (true) {
            val frame = ByteArray(frameBytes)
            if (input.readNBytes(frame, 0, frameBytes) < frameBytes) return
            onFrame(frame, System.nanoTime(), encoder)
        }
    }

    private fun createEncoder(): AacEncoder? =
        when (codec) {
            AudioCodec.Pcm -> null
            AudioCodec.AacLc,
            AudioCodec.AacLcAdts ->
                AacEncoder.create(config, isAdts = codec == AudioCodec.AacLcAdts)
        }

    private fun onFrame(frame: ByteArray, capturedNanos: Long, encoder: AacEncoder?) {
        val isChanged = lock.withLock {
            val wasStarted = isStarted
            when {
                !isAllowed -> {}
                isActive || isStarted && !isSilent(frame) ->
                    sendFrameLocked(frame, capturedNanos, encoder)
                isStarted && carQueueEndNanos - System.nanoTime() <= 0 -> stopLocked()
            }
            isStarted != wasStarted
        }
        if (isChanged) onStartedOrStopped()
    }

    private fun sendFrameLocked(frame: ByteArray, capturedNanos: Long, encoder: AacEncoder?) {
        if (!isStarted) {
            startLocked()
            encoder?.flush()
        }
        val timeUs = TimeUnit.NANOSECONDS.toMicros(capturedNanos)
        if (encoder == null) sendLocked(timeUs, frame, frameNanos)
        else encodeLocked(encoder, timeUs, frame)
    }

    private fun encodeLocked(encoder: AacEncoder, timeUs: Long, pcm: ByteArray) {
        val frames = encoder.encode(pcm, timeUs)
        val codecConfig = encoder.codecConfig
        if (!isCodecConfigSent && codecConfig != null) {
            send(MediaMessageType.CODEC_CONFIG, codecConfig)
            isCodecConfigSent = true
        }
        frames.forEach { sendLocked(it.timeUs, it.data, encoder.frameNanos) }
    }

    private fun stop() {
        val wasStarted = lock.withLock { isStarted.also { if (it) stopLocked() } }
        if (wasStarted) onStartedOrStopped()
    }

    private fun startLocked() {
        isStarted = true
        session++
        isCodecConfigSent = false
        unacked = 0
        carQueueEndNanos = 0L
        send(MediaMessageType.START, mediaStart(session, config.index))
        Log.i(TAG, "Started audio session $session on channel $channel")
    }

    private fun stopLocked() {
        isStarted = false
        unacked = 0
        send(MediaMessageType.STOP, ByteArray(0))
        Log.i(TAG, "Stopped audio session $session on channel $channel")
    }

    private fun sendLocked(timeUs: Long, data: ByteArray, durationNanos: Long) {
        var remainingNanos = durationNanos
        while (unacked >= maxUnacked && isStarted) {
            if (remainingNanos <= 0) return
            remainingNanos = acked.awaitNanos(remainingNanos)
        }
        if (!isStarted) return
        unacked++
        send(MediaMessageType.DATA, mediaData(timeUs, data))
        hasSentFrame = true
        hasWorked = true
        carQueueEndNanos = maxOf(carQueueEndNanos, System.nanoTime()) + durationNanos
    }
}

private fun isSilent(frame: ByteArray): Boolean = frame.all { it == 0.toByte() }
