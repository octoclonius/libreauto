package io.github.octoclonius.libreauto.projection

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CarPingTest {

    private var nowNanos = 0L
    private val pings = mutableListOf<Long>()
    private var silences = 0
    private val ping = CarPing({ nowNanos }, { pings += it }, { silences++ })

    private fun advanceMillis(millis: Long) {
        nowNanos += TimeUnit.MILLISECONDS.toNanos(millis)
    }

    @Test
    fun aCarHeardWithinTheTimeoutIsPingedWithTheTime() {
        advanceMillis(CarPing.PING_TIMEOUT_MILLIS - 1)
        assertTrue(ping.ping())
        assertEquals(listOf(nowNanos), pings)
        assertEquals(0, silences)
        assertNull(ping.failure)
    }

    @Test
    fun aCarSilentForTheTimeoutEndsTheConnectionWithoutAPing() {
        advanceMillis(CarPing.PING_TIMEOUT_MILLIS)
        assertFalse(ping.ping())
        assertEquals(emptyList<Long>(), pings)
        assertEquals(1, silences)
        assertNotNull(ping.failure)
    }

    @Test
    fun hearingFromTheCarRestartsTheTimeout() {
        advanceMillis(CarPing.PING_TIMEOUT_MILLIS - 1)
        ping.onHeard()
        advanceMillis(CarPing.PING_TIMEOUT_MILLIS - 1)
        assertTrue(ping.ping())
        assertEquals(0, silences)
    }

    @Test
    fun aSilentCarIsReportedOnceAndNotPingedAgain() {
        val reports = CountDownLatch(2)
        val silent = CarPing({ nowNanos }, { pings += it }, { reports.countDown() })
        advanceMillis(CarPing.PING_TIMEOUT_MILLIS)
        silent.start()
        assertFalse(reports.await(3 * CarPing.PING_INTERVAL_MILLIS, TimeUnit.MILLISECONDS))
        silent.close()
        assertEquals(1L, reports.count)
        assertEquals(emptyList<Long>(), pings)
    }

    @Test
    fun closingStopsThePingsWithoutEndingTheConnection() {
        ping.start()
        ping.close()
        ping.close()
        assertEquals(emptyList<Long>(), pings)
        assertEquals(0, silences)
        assertNull(ping.failure)
    }

    @Test
    fun aPingNeverStartedCloses() {
        ping.close()
        assertEquals(0, silences)
    }
}
