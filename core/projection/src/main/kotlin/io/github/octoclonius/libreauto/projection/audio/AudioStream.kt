package io.github.octoclonius.libreauto.projection.audio

import android.os.ParcelFileDescriptor
import android.util.Log
import io.github.octoclonius.libreauto.projection.closeAll
import io.github.octoclonius.libreauto.protocol.media.AudioCodec
import io.github.octoclonius.libreauto.protocol.media.MediaMessageType
import io.github.octoclonius.libreauto.protocol.media.PcmConfig
import io.github.octoclonius.libreauto.protocol.media.mediaData
import io.github.octoclonius.libreauto.protocol.media.mediaStart
import io.github.octoclonius.libreauto.protocol.media.pcmFrameBytes
import java.io.Closeable
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.thread
import kotlin.concurrent.withLock

internal class AudioStream(
    private val channel: Int,
    private val codec: AudioCodec,
    private val config: PcmConfig,
    private val frameSamples: Int,
    private val maxUnacked: Int,
    private val send: (type: Int, body: ByteArray) -> Unit,
    private val onStartedOrStopped: () -> Unit,
) : Closeable {

    companion object {
        private const val TAG = "AudioStream"
    }

    private val frameNanos = TimeUnit.SECONDS.toNanos(frameSamples.toLong()) / config.sampleRate

    private val lock = ReentrantLock()
    private val acked = lock.newCondition()
    private var isActive = false
    private var isTailing = false
    private var isAllowed = false
    private var isStarted = false
    private var session = 0
    private var isCodecConfigSent = false
    private var unacked = 0
    private var carQueueEndNanos = 0L
    private val drainTimer = Executors.newSingleThreadScheduledExecutor {
        Thread(it, "audio-stream-drain")
    }
    private var input: InputStream? = null
    private var reader: Thread? = null
    @Volatile private var isClosed = false

    val isIdle: Boolean
        get() = lock.withLock { !isStarted }

    fun read(pipe: ParcelFileDescriptor) {
        stopReading()
        val stream = ParcelFileDescriptor.AutoCloseInputStream(pipe)
        input = stream
        reader = thread(isDaemon = true, name = "audio-stream") { readFrames(stream) }
    }

    fun setActive(isActive: Boolean) {
        lock.withLock {
            this.isActive = isActive
            isTailing = !isActive && isStarted
        }
    }

    fun setAllowed(isAllowed: Boolean) {
        val stopped = lock.withLock {
            this.isAllowed = isAllowed
            if (!isAllowed) isTailing = false
            if (!isAllowed && isStarted) {
                stopLocked()
                true
            } else {
                false
            }
        }
        if (stopped) onStartedOrStopped()
    }

    fun onAck(ackedSession: Int?, count: Int) {
        lock.withLock {
            if (ackedSession != null && ackedSession != session) return
            unacked -= minOf(count, unacked)
            acked.signalAll()
        }
    }

    override fun close() {
        isClosed = true
        closeAll(TAG) {
            step("Stopping the drain timer") { drainTimer.shutdownNow() }
            step("Stopping reading the diverted audio") { stopReading() }
            step("Stopping the stream") {
                lock.withLock {
                    acked.signalAll()
                    if (isStarted) stopLocked()
                }
            }
        }
    }

    private fun stopReading() {
        input?.close()
        reader?.join()
        input = null
        reader = null
    }

    private fun readFrames(input: InputStream) {
        val frameBytes = pcmFrameBytes(config, frameSamples)
        val encoder =
            when (codec) {
                AudioCodec.PCM -> null
                AudioCodec.AAC_LC,
                AudioCodec.AAC_LC_ADTS ->
                    AacEncoder.create(config, isAdts = codec == AudioCodec.AAC_LC_ADTS)
                        ?: run {
                            input.close()
                            return
                        }
            }
        try {
            while (!isClosed) {
                val frame = ByteArray(frameBytes)
                if (input.readNBytes(frame, 0, frameBytes) < frameBytes) break
                onFrame(frame, System.nanoTime(), encoder)
            }
        } catch (e: IOException) {
            if (!isClosed) Log.w(TAG, "Reading the diverted audio of channel $channel failed", e)
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Encoding the diverted audio of channel $channel failed", e)
        } finally {
            encoder?.close()
        }
        endTail()
    }

    private fun onFrame(frame: ByteArray, capturedNanos: Long, encoder: AacEncoder?) {
        if (isTailingWith(frame)) {
            endTail()
            return
        }
        val started = lock.withLock {
            if (!isAllowed || (!isActive && !isTailing)) return
            val starting = !isStarted
            if (starting) {
                startLocked()
                encoder?.flush()
            }
            val timeUs = TimeUnit.NANOSECONDS.toMicros(capturedNanos)
            if (encoder == null) sendLocked(timeUs, frame, frameNanos)
            else encodeLocked(encoder, timeUs, frame)
            starting
        }
        if (started) onStartedOrStopped()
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

    private fun isTailingWith(frame: ByteArray): Boolean =
        lock.withLock { isTailing } && frame.all { it == 0.toByte() }

    private fun endTail() {
        val stopped = lock.withLock {
            isTailing = false
            stopWhenCarQueueEmptyLocked()
        }
        if (stopped) onStartedOrStopped()
    }

    private fun stopWhenCarQueueEmptyLocked(): Boolean {
        if (!isStarted || isActive || isTailing) return false
        val remainingNanos = carQueueEndNanos - System.nanoTime()
        if (remainingNanos > 0) {
            val drainingSession = session
            drainTimer.schedule(
                Runnable { onCarQueueEmpty(drainingSession) },
                remainingNanos,
                TimeUnit.NANOSECONDS,
            )
            return false
        }
        stopLocked()
        return true
    }

    private fun onCarQueueEmpty(drainingSession: Int) {
        val stopped = lock.withLock { drainingSession == session && stopWhenCarQueueEmptyLocked() }
        if (stopped) onStartedOrStopped()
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
        while (unacked >= maxUnacked && isStarted && !isClosed) {
            if (remainingNanos <= 0) return
            remainingNanos = acked.awaitNanos(remainingNanos)
        }
        if (!isStarted || isClosed) return
        unacked++
        send(MediaMessageType.DATA, mediaData(timeUs, data))
        carQueueEndNanos = maxOf(carQueueEndNanos, System.nanoTime()) + durationNanos
    }
}
