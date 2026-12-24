package io.github.octoclonius.libreauto.projection.video

import android.util.Log
import io.github.octoclonius.libreauto.projection.closeAll
import io.github.octoclonius.libreauto.projection.display.CarLayout
import io.github.octoclonius.libreauto.projection.display.CarScreen
import io.github.octoclonius.libreauto.projection.singleThreadExecutor
import io.github.octoclonius.libreauto.protocol.media.MediaMessageType
import io.github.octoclonius.libreauto.protocol.media.VideoCodec
import io.github.octoclonius.libreauto.protocol.media.VideoFormat
import io.github.octoclonius.libreauto.protocol.media.mediaStart
import java.io.Closeable
import java.util.concurrent.ExecutorService

internal class VideoStream(
    private val channel: Int,
    @Volatile private var layout: CarLayout,
    private val configIndex: Int,
    private val codec: VideoCodec,
    private val decoderDepth: Int,
    private val maxUnacked: Int,
    private val send: (type: Int, body: ByteArray) -> Boolean,
    private val screen: CarScreen,
    private val profiler: VideoProfiler,
) : Closeable {

    companion object {
        private const val TAG = "VideoStream"
        private const val FIRST_SESSION = 0
    }

    private val executor: ExecutorService = singleThreadExecutor("video-stream")
    private var session = FIRST_SESSION
    @Volatile private var encoder: VideoEncoder? = null
    private val screenLock = Any()
    private var compositor: VideoCompositor? = null

    fun start() {
        executor.execute(::setUp)
        resume()
    }

    fun resume() {
        val started =
            VideoEncoder(
                channel,
                { layout },
                codec,
                maxUnacked,
                bitRate(layout.format),
                session,
                send,
                profiler,
            )
        encoder = started
        executor.execute {
            val current = compositor
            if (current == null) {
                Log.w(
                    TAG,
                    "No video session ${started.session} on channel $channel without a compositor",
                )
                return@execute
            }
            if (!send(MediaMessageType.START, mediaStart(started.session, configIndex))) {
                return@execute
            }
            Log.i(
                TAG,
                "Started video session ${started.session} on channel $channel with config $configIndex",
            )
            started.run(current)
        }
    }

    fun pause() {
        val stopped = encoder ?: return
        encoder = null
        stopped.close()
        session++
        executor.execute {
            if (send(MediaMessageType.STOP, ByteArray(0))) {
                Log.i(TAG, "Stopped video session ${stopped.session} on channel $channel")
            }
        }
    }

    fun updateLayout(layout: CarLayout, onApplied: () -> Unit) {
        val bitRate = bitRate(layout.format)
        if (bitRate != bitRate(this.layout.format)) encoder?.setBitRate(bitRate)
        synchronized(screenLock) {
            this.layout = layout
            screen.resize(layout)
            val current = compositor
            if (current == null) {
                onApplied()
            } else {
                current.setLayout(layout.format, screen.areas(layout)) { lastFrameNanos ->
                    val drawing = encoder
                    if (lastFrameNanos == null || drawing == null) {
                        onApplied()
                    } else {
                        drawing.afterFrame(lastFrameNanos, onApplied)
                    }
                }
            }
        }
    }

    fun acknowledge(ackedSession: Int?, count: Int) {
        val current = encoder ?: return
        if (ackedSession != null && ackedSession != current.session) return
        current.acknowledge(count)
    }

    override fun close() {
        encoder?.close()
        encoder = null
        executor.execute(::release)
        executor.shutdown()
    }

    private fun setUp() {
        synchronized(screenLock) {
            try {
                val created =
                    VideoCompositor(layout.format, screen.areas(layout), decoderDepth, profiler) {
                        Log.w(TAG, "Drawing the video of channel $channel failed", it)
                        encoder?.close()
                    }
                compositor = created
                screen.attach(created, layout)
            } catch (e: IllegalStateException) {
                Log.w(TAG, "The compositor of channel $channel failed", e)
                release()
            }
        }
    }

    private fun bitRate(format: VideoFormat): Int =
        EncoderSettings.bitRate(codec, format.pixelsOutsideCutouts, format.framesPerSecond)

    private fun release() {
        synchronized(screenLock) {
            closeAll(TAG) {
                step("Detaching the screen") { screen.detach() }
                step("Releasing the compositor") { compositor?.close() }
            }
            compositor = null
        }
    }
}
