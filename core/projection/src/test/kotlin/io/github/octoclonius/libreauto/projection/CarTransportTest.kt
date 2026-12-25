package io.github.octoclonius.libreauto.projection

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import org.junit.jupiter.api.assertThrows

@Timeout(10, unit = TimeUnit.SECONDS)
class CarTransportTest {

    private class FakeTransport : CarTransport {
        override val input: InputStream = InputStream.nullInputStream()
        override val output: OutputStream = OutputStream.nullOutputStream()
        val closed = CountDownLatch(1)

        override fun close() {
            closed.countDown()
        }
    }

    private val transport = FakeTransport()

    @Test
    fun aBlockThatEndsReturnsItsResultAndLeavesTheTransportOpen() {
        assertEquals("result", runBlocking { transport.runCancellable { "result" } })
        assertEquals(1, transport.closed.count)
    }

    @Test
    fun aBlockThatFailsThrowsItsFailure() {
        assertThrows<IOException> {
            runBlocking { transport.runCancellable { throw IOException("broken") } }
        }
    }

    @Test
    fun cancelingClosesTheTransportWaitsForTheBlockAndGoesNoFurther() {
        val steps = mutableListOf<String>()
        val running = CountDownLatch(1)
        runBlocking {
            val job =
                launch(Dispatchers.IO) {
                    transport.runCancellable {
                        running.countDown()
                        transport.closed.await()
                        steps += "block ended"
                    }
                    steps += "went on"
                }
            running.await()
            job.cancelAndJoin()
            steps += "joined"
        }
        assertEquals(listOf("block ended", "joined"), steps)
    }
}
