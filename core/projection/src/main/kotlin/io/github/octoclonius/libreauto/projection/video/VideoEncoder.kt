package io.github.octoclonius.libreauto.projection.video

import android.media.MediaCodec
import android.media.MediaFormat
import android.os.Bundle
import android.os.Handler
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

internal class VideoEncoder(
    private val channel: Int,
    private val layout: () -> CarLayout,
    private val codec: VideoCodec,
    private val maxUnacked: Int,
    private val bitRate: Int,
    val session: Int,
    private val handler: Handler,
    private val send: (type: Int, body: ByteArray) -> Boolean,
    private val onFailed: (VideoEncoder, Exception) -> Unit,
) : Closeable {

    companion object {
        private const val TAG = "VideoEncoder"
    }

    private val sentActions = FrameSentActions()
    private val outputs = ArrayDeque<Pair<Int, MediaCodec.BufferInfo>>()
    private var unacked = 0
    private var mediaCodec: MediaCodec? = null
    private var input: Surface? = null
    private var compositor: VideoCompositor? = null
    @Volatile
    var hasSentFrame = false
        private set

    private val callback =
        object : MediaCodec.Callback() {
            override fun onOutputBufferAvailable(
                codec: MediaCodec,
                index: Int,
                info: MediaCodec.BufferInfo,
            ) {
                outputs.addLast(index to info)
                sendOutputs()
            }

            override fun onError(codec: MediaCodec, e: MediaCodec.CodecException) {
                fail(e)
            }

            override fun onInputBufferAvailable(codec: MediaCodec, index: Int) {}

            override fun onOutputFormatChanged(codec: MediaCodec, format: MediaFormat) {}
        }

    fun start(compositor: VideoCompositor) {
        guarded {
            val configured = layout().format
            val width = configured.frameWidth
            val height = configured.frameHeight
            val framesPerSecond = configured.framesPerSecond
            val encoderFormat =
                EncoderSettings.format(VideoMode(codec, width, height, framesPerSecond), bitRate)
            val name =
                checkNotNull(findEncoder(encoderFormat)) {
                        "No $codec encoder for ${width}x$height at $framesPerSecond fps"
                    }
                    .name
            val encoder = MediaCodec.createByCodecName(name)
            mediaCodec = encoder
            encoder.setCallback(callback, handler)
            encoder.configure(encoderFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val surface = encoder.createInputSurface()
            input = surface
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
            this.compositor = compositor
            compositor.attach(surface) { handler.post { fail(it) } }
        }
    }

    fun onAck(count: Int) {
        handler.post {
            unacked -= minOf(count, unacked)
            sendOutputs()
        }
    }

    fun setBitRate(bitRate: Int) {
        handler.post {
            guarded {
                val encoder = mediaCodec ?: return@post
                encoder.setParameters(
                    Bundle().apply { putInt(MediaCodec.PARAMETER_KEY_VIDEO_BITRATE, bitRate) }
                )
                Log.i(
                    TAG,
                    "Changed the bit rate of session $session on channel $channel to $bitRate bit/s",
                )
            }
        }
    }

    fun afterFrame(presentationNanos: Long, action: () -> Unit) {
        handler.post {
            sentActions.afterFrame(TimeUnit.NANOSECONDS.toMicros(presentationNanos), action)
        }
    }

    override fun close() {
        handler.post(::release)
    }

    private fun sendOutputs() {
        guarded {
            while (true) {
                val encoder = mediaCodec ?: return
                val (index, info) = outputs.firstOrNull() ?: return
                val isConfig = info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                val isFrame = !isConfig && info.size > 0
                if (isFrame && unacked >= maxUnacked) return
                outputs.removeFirst()
                val buffer = checkNotNull(encoder.getOutputBuffer(index))
                val data = ByteArray(buffer.remaining()).also { buffer.get(it) }
                val qp =
                    encoder
                        .getOutputFormat(index)
                        .getNumber(MediaFormat.KEY_VIDEO_QP_AVERAGE)
                        ?.toInt()
                encoder.releaseOutputBuffer(index, false)
                if (isConfig) {
                    send(MediaMessageType.CODEC_CONFIG, data)
                    continue
                }
                if (isFrame) {
                    unacked++
                    if (!send(MediaMessageType.DATA, mediaData(info.presentationTimeUs, data))) {
                        return
                    }
                    hasSentFrame = true
                    sentActions.onFrameSent(info.presentationTimeUs)
                }
                val isKeyFrame = isFrame && info.flags and MediaCodec.BUFFER_FLAG_KEY_FRAME != 0
                compositor?.onFrameSent(info.presentationTimeUs, qp, isKeyFrame)
            }
        }
    }

    private inline fun guarded(block: () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            fail(e)
        }
    }

    private fun fail(cause: Exception) {
        release()
        onFailed(this, cause)
    }

    private fun release() {
        sentActions.close()
        val encoder = mediaCodec ?: return
        mediaCodec = null
        compositor?.detach()
        encoder.release()
        input?.release()
        Log.i(TAG, "Released the encoder of session $session on channel $channel")
    }
}
