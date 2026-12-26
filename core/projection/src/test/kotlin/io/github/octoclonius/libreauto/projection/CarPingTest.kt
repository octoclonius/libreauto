package io.github.octoclonius.libreauto.projection

import java.io.IOException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class CarPingTest {

    companion object {
        private const val WAIT_MILLIS = 100L
    }

    @Volatile private var nowMillis = 0L
    private val ping = CarPing { nowMillis }

    private fun assertStillWaiting() {
        runBlocking { withTimeoutOrNull(WAIT_MILLIS) { ping.awaitSilence() } }
    }

    private fun assertSilent() {
        assertThrows<IOException> { runBlocking { ping.awaitSilence() } }
    }

    @Test
    fun aCarSilentForTheTimeoutEndsTheConnection() {
        ping.onHeard()
        nowMillis += CarPing.PING_TIMEOUT_MILLIS
        assertSilent()
    }

    @Test
    fun hearingFromTheCarRestartsTheTimeout() {
        ping.onHeard()
        nowMillis += CarPing.PING_TIMEOUT_MILLIS - 1
        assertStillWaiting()
        ping.onHeard()
        nowMillis += CarPing.PING_TIMEOUT_MILLIS - 1
        assertStillWaiting()
        nowMillis += 1
        assertSilent()
    }

    @Test
    fun aCarThatHasNotSpokenYetMayStaySilent() {
        nowMillis += 2 * CarPing.PING_TIMEOUT_MILLIS
        assertStillWaiting()
    }
}
