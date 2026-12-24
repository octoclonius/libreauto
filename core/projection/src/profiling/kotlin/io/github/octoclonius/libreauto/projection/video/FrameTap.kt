package io.github.octoclonius.libreauto.projection.video

import android.opengl.GLES20
import android.util.Log
import io.github.octoclonius.libreauto.projection.singleThreadExecutor
import java.io.Closeable
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.ExecutorService
import java.util.concurrent.RejectedExecutionException

internal class FrameTap(
    private val directory: File,
    private val width: Int,
    private val height: Int,
    private val record: (String) -> Unit,
) : Closeable {

    companion object {
        private const val TAG = "FrameTap"
        private const val BURST_US = 1_000_000L
        private const val PERIOD_US = 10_000_000L
        private const val MAX_BUFFERS = 6
        private const val BYTES_PER_PIXEL = 4
    }

    private val writer: ExecutorService = singleThreadExecutor("frame-tap")
    private val free = ConcurrentLinkedQueue<ByteBuffer>()
    private var allocated = 0
    private var firstTimeUs: Long? = null

    init {
        directory.mkdirs()
    }

    fun onDrawn(presentationTimeUs: Long) {
        val firstUs = firstTimeUs ?: presentationTimeUs.also { firstTimeUs = it }
        if ((presentationTimeUs - firstUs) % PERIOD_US >= BURST_US) return
        val buffer = free.poll() ?: allocate()
        if (buffer == null) {
            record("tap_skipped,$presentationTimeUs,${System.nanoTime()},,")
            return
        }
        val startNanos = System.nanoTime()
        buffer.clear()
        GLES20.glReadPixels(0, 0, width, height, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, buffer)
        val endNanos = System.nanoTime()
        record("tapped,$presentationTimeUs,$endNanos,${endNanos - startNanos},")
        try {
            writer.execute { save(presentationTimeUs, buffer) }
        } catch (_: RejectedExecutionException) {
            free.offer(buffer)
        }
    }

    private fun save(presentationTimeUs: Long, buffer: ByteBuffer) {
        try {
            FileOutputStream(File(directory, "$presentationTimeUs.rgba")).use {
                buffer.rewind()
                it.channel.write(buffer)
            }
        } catch (e: IOException) {
            Log.w(TAG, "Saving frame $presentationTimeUs failed", e)
        }
        free.offer(buffer)
    }

    private fun allocate(): ByteBuffer? {
        if (allocated >= MAX_BUFFERS) return null
        allocated++
        return ByteBuffer.allocateDirect(width * height * BYTES_PER_PIXEL)
    }

    override fun close() {
        writer.shutdown()
    }
}
