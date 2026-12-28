package io.github.octoclonius.libreauto.projection.video

import android.util.Log
import io.github.octoclonius.libreauto.projection.closeAll
import io.github.octoclonius.libreauto.projection.display.CarLayout
import io.github.octoclonius.libreauto.projection.display.CarScreen
import io.github.octoclonius.libreauto.projection.media.mediaFailure
import io.github.octoclonius.libreauto.protocol.media.MediaMessageType
import io.github.octoclonius.libreauto.protocol.media.VideoCodec
import io.github.octoclonius.libreauto.protocol.media.VideoFormat
import io.github.octoclonius.libreauto.protocol.media.mediaStart
import java.io.Closeable
import java.io.IOException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal class VideoStream(
    private val channel: Int,
    @Volatile private var layout: CarLayout,
    private val configIndex: Int,
    private val codec: VideoCodec,
    private val decoderDepth: Int,
    private val maxUnacked: Int,
    private val send: (type: Int, body: ByteArray) -> Boolean,
    private val screen: CarScreen,
    private val scope: CoroutineScope,
    private val onFailed: (IOException) -> Unit,
) : Closeable {

    companion object {
        private const val TAG = "VideoStream"
        private const val FIRST_SESSION = 0
    }

    private val executor: ExecutorService = Executors.newSingleThreadExecutor {
        Thread(it, "video-stream").apply { isDaemon = true }
    }
    private var session = FIRST_SESSION
    private var hasWorked = false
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
            )
        encoder = started
        executor.execute {
            val current = compositor ?: return@execute
            if (!send(MediaMessageType.START, mediaStart(started.session, configIndex))) {
                return@execute
            }
            Log.i(
                TAG,
                "Started video session ${started.session} on channel $channel with config $configIndex",
            )
            try {
                started.run(current)
            } catch (e: Exception) {
                scope.launch { onEncoderFailed(started, e) }
            }
        }
    }

    fun pause() {
        val stopped = encoder ?: return
        encoder = null
        stopped.close()
        if (stopped.hasSentFrame) hasWorked = true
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

    fun onAck(ackedSession: Int?, count: Int) {
        val current = encoder ?: return
        if (ackedSession != null && ackedSession != current.session) return
        current.onAck(count)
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
                    VideoCompositor(layout.format, screen.areas(layout), decoderDepth) {
                        scope.launch { fail(it) }
                    }
                compositor = created
                screen.attach(created, layout)
            } catch (e: RuntimeException) {
                scope.launch { fail(e) }
            }
        }
    }

    private fun onEncoderFailed(failed: VideoEncoder, cause: Exception) {
        when {
            encoder !== failed ->
                Log.w(TAG, "The stopped encoder of channel $channel failed", cause)
            failed.hasSentFrame -> {
                Log.w(TAG, "Restarting the encoder of channel $channel", cause)
                pause()
                resume()
            }
            else -> fail(cause)
        }
    }

    private fun fail(cause: Exception) {
        onFailed(mediaFailure(channel, hasWorked || encoder?.hasSentFrame == true, cause))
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
