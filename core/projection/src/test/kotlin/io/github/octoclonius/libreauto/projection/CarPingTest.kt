package io.github.octoclonius.libreauto.projection

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class CarPingTest {

    @Volatile private var nowNanos = 0L
    private val pings = mutableListOf<Long>()
    private var silences = 0
    private val ping = CarPing({ nowNanos }, { silences++ })

    @AfterEach
    fun close() {
        ping.close()
    }

    private fun hearWithoutThePinger() {
        ping.onHeard()
        ping.close()
    }

    private fun advanceMillis(millis: Long) {
        nowNanos += TimeUnit.MILLISECONDS.toNanos(millis)
    }

    @Test
    fun aCarHeardWithinTheTimeoutIsPingedWithTheTime() {
        ping.sendPings { pings += it }
        hearWithoutThePinger()
        advanceMillis(CarPing.PING_TIMEOUT_MILLIS - 1)
        assertTrue(ping.ping())
        assertEquals(listOf(nowNanos), pings)
        assertEquals(0, silences)
        assertNull(ping.failure)
    }

    @Test
    fun aCarSilentForTheTimeoutEndsTheConnectionWithoutAPing() {
        ping.sendPings { pings += it }
        hearWithoutThePinger()
        advanceMillis(CarPing.PING_TIMEOUT_MILLIS)
        assertFalse(ping.ping())
        assertEquals(emptyList<Long>(), pings)
        assertEquals(1, silences)
        assertNotNull(ping.failure)
    }

    @Test
    fun hearingFromTheCarRestartsTheTimeout() {
        hearWithoutThePinger()
        advanceMillis(CarPing.PING_TIMEOUT_MILLIS - 1)
        ping.onHeard()
        advanceMillis(CarPing.PING_TIMEOUT_MILLIS - 1)
        assertTrue(ping.ping())
        assertEquals(0, silences)
    }

    @Test
    fun aSilentCarIsReportedOnceAndNotPingedAgain() {
        val reports = CountDownLatch(2)
        val silent = CarPing({ nowNanos }, { reports.countDown() })
        silent.sendPings { pings += it }
        silent.onHeard()
        advanceMillis(CarPing.PING_TIMEOUT_MILLIS)
        assertFalse(reports.await(3 * CarPing.PING_INTERVAL_MILLIS, TimeUnit.MILLISECONDS))
        silent.close()
        assertEquals(1L, reports.count)
        assertEquals(emptyList<Long>(), pings)
    }

    @Test
    fun closingStopsThePingsWithoutEndingTheConnection() {
        ping.sendPings { pings += it }
        ping.onHeard()
        ping.close()
        ping.close()
        assertEquals(emptyList<Long>(), pings)
        assertEquals(0, silences)
        assertNull(ping.failure)
    }

    @Test
    fun aCarThatHasNotSpokenYetMayStaySilent() {
        val silent = CountDownLatch(1)
        val booting = CarPing({ nowNanos }, silent::countDown)
        advanceMillis(2 * CarPing.PING_TIMEOUT_MILLIS)
        assertFalse(silent.await(2 * CarPing.PING_INTERVAL_MILLIS, TimeUnit.MILLISECONDS))
        booting.close()
    }

    @Test
    fun aCarThatGoesSilentBeforePingsAreSentEndsTheConnection() {
        hearWithoutThePinger()
        advanceMillis(CarPing.PING_TIMEOUT_MILLIS)
        assertFalse(ping.ping())
        assertEquals(1, silences)
    }
}
