package io.github.octoclonius.libreauto.projection.video

import android.media.MediaCodec
import android.media.MediaFormat
import android.os.Bundle
import android.util.Log
import android.view.Surface
import io.github.octoclonius.libreauto.projection.display.CarLayout
import io.github.octoclonius.libreauto.projection.media.findEncoder
import io.github.octoclonius.libreauto.protocol.media.MediaMessageType
import io.github.octoclonius.libreauto.protocol.media.VideoCodec
import io.github.octoclonius.libreauto.protocol.media.VideoMode
import io.github.octoclonius.libreauto.protocol.media.mediaData
import java.io.Closeable
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

internal class VideoEncoder(
    private val channel: Int,
    private val layout: () -> CarLayout,
    private val codec: VideoCodec,
    private val maxUnacked: Int,
    @Volatile private var bitRate: Int,
    val session: Int,
    private val send: (type: Int, body: ByteArray) -> Boolean,
) : Closeable {

    companion object {
        private const val TAG = "VideoEncoder"
        private const val DEQUEUE_TIMEOUT_US = 100_000L
    }

    private val lock = ReentrantLock()
    private val permitFreed = lock.newCondition()
    private var unacked = 0
    private val sentActions = FrameSentActions()
    @Volatile private var isClosed = false
    @Volatile
    var hasSentFrame = false
        private set

    @Volatile private var mediaCodec: MediaCodec? = null

    fun onAck(count: Int) {
        lock.withLock {
            unacked -= minOf(count, unacked)
            permitFreed.signalAll()
        }
    }

    override fun close() {
        lock.withLock {
            isClosed = true
            permitFreed.signalAll()
        }
        sentActions.close()
    }

    fun afterFrame(presentationNanos: Long, action: () -> Unit) {
        sentActions.afterFrame(TimeUnit.NANOSECONDS.toMicros(presentationNanos), action)
    }

    fun setBitRate(bitRate: Int) {
        this.bitRate = bitRate
        val current = mediaCodec ?: return
        try {
            current.setParameters(
                Bundle().apply { putInt(MediaCodec.PARAMETER_KEY_VIDEO_BITRATE, bitRate) }
            )
            Log.i(
                TAG,
                "Changed the bit rate of session $session on channel $channel to $bitRate bit/s",
            )
        } catch (e: IllegalStateException) {
            Log.w(TAG, "Changing the bit rate of session $session on channel $channel failed", e)
        }
    }

    fun run(compositor: VideoCompositor) {
        val configured = layout().format
        val width = configured.frameWidth
        val height = configured.frameHeight
        val framesPerSecond = configured.framesPerSecond
        val bitRate = this.bitRate
        val encoderFormat =
            EncoderSettings.format(VideoMode(codec, width, height, framesPerSecond), bitRate)
        val name =
            checkNotNull(findEncoder(encoderFormat)) {
                    "No $codec encoder for ${width}x$height at $framesPerSecond fps"
                }
                .name
        val encoder = MediaCodec.createByCodecName(name)
        var surface: Surface? = null
        try {
            encoder.configure(encoderFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val input = encoder.createInputSurface()
            surface = input
            encoder.start()
            val layout = layout()
            val format = layout.format
            Log.i(
                TAG,
                "Encoding session $session on channel $channel in $codec: ${width}x$height at $framesPerSecond fps and " +
                    "$bitRate bit/s with $name, showing " +
                    "${format.visibleWidth}x${format.visibleHeight} inside " +
                    "margins ${format.margins} from a " +
                    "${format.displayWidth}x${format.displayHeight} area at " +
                    "${format.density} dpi: apps in ${layout.apps} at ${layout.appsDensity} dpi",
            )
            mediaCodec = encoder
            if (this.bitRate != bitRate) setBitRate(this.bitRate)
            var failure: RuntimeException? = null
            compositor.attach(input) {
                failure = it
                close()
            }
            drain(encoder, compositor)
            failure?.let { throw it }
        } finally {
            close()
            mediaCodec = null
            compositor.detach()
            encoder.release()
            surface?.release()
            Log.i(TAG, "Released the encoder of session $session on channel $channel")
        }
    }

    private fun drain(encoder: MediaCodec, compositor: VideoCompositor) {
        val info = MediaCodec.BufferInfo()
        while (!isClosed) {
            val index = encoder.dequeueOutputBuffer(info, DEQUEUE_TIMEOUT_US)
            if (index < 0) continue
            val buffer = checkNotNull(encoder.getOutputBuffer(index))
            val data = ByteArray(buffer.remaining()).also { buffer.get(it) }
            val qp =
                encoder.getOutputFormat(index).getNumber(MediaFormat.KEY_VIDEO_QP_AVERAGE)?.toInt()
            encoder.releaseOutputBuffer(index, false)
            when {
                info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0 ->
                    if (!send(MediaMessageType.CODEC_CONFIG, data)) return
                data.isNotEmpty() -> {
                    val isKeyFrame = info.flags and MediaCodec.BUFFER_FLAG_KEY_FRAME != 0
                    if (!takePermit()) continue
                    if (!send(MediaMessageType.DATA, mediaData(info.presentationTimeUs, data))) {
                        return
                    }
                    hasSentFrame = true
                    sentActions.onFrameSent(info.presentationTimeUs)
                    compositor.onFrameSent(info.presentationTimeUs, qp, isKeyFrame)
                }
                else -> compositor.onFrameSent(info.presentationTimeUs, qp, isKeyFrame = false)
            }
        }
    }

    private fun takePermit(): Boolean = lock.withLock {
        while (unacked >= maxUnacked && !isClosed) permitFreed.await()
        if (isClosed) return false
        unacked++
        true
    }
}
