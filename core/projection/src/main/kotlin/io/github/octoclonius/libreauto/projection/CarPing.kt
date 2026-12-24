package io.github.octoclonius.libreauto.projection

import java.io.Closeable
import java.io.IOException
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

internal class CarPing(
    private val uptimeNanos: () -> Long,
    private val sendPing: (timestamp: Long) -> Unit,
    private val onSilent: () -> Unit,
) : Closeable {

    companion object {
        const val PING_INTERVAL_MILLIS = 1_000L
        const val PING_TIMEOUT_MILLIS = 8_000L
        private val PING_TIMEOUT_NANOS = TimeUnit.MILLISECONDS.toNanos(PING_TIMEOUT_MILLIS)
    }

    @Volatile private var lastHeardNanos = uptimeNanos()
    private val closed = CountDownLatch(1)
    private val pinger =
        thread(start = false, isDaemon = true, name = "car-ping") { pingUntilSilent() }

    @Volatile
    var failure: IOException? = null
        private set

    fun start() {
        pinger.start()
    }

    fun onHeard() {
        lastHeardNanos = uptimeNanos()
    }

    override fun close() {
        closed.countDown()
        pinger.join()
    }

    fun ping(): Boolean {
        val nowNanos = uptimeNanos()
        val silenceNanos = nowNanos - lastHeardNanos
        if (silenceNanos >= PING_TIMEOUT_NANOS) {
            val silenceMillis = TimeUnit.NANOSECONDS.toMillis(silenceNanos)
            failure = IOException("Heard nothing from the car for $silenceMillis ms")
            onSilent()
            return false
        }
        sendPing(nowNanos)
        return true
    }

    private fun pingUntilSilent() {
        while (!closed.await(PING_INTERVAL_MILLIS, TimeUnit.MILLISECONDS)) {
            if (!ping()) return
        }
    }
}
