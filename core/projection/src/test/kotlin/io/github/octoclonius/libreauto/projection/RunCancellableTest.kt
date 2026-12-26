package io.github.octoclonius.libreauto.projection

import java.io.IOException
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
class RunCancellableTest {

    private val canceled = CountDownLatch(1)

    @Test
    fun aBlockThatEndsReturnsItsResultAndCancelsNothing() {
        assertEquals("result", runBlocking { runCancellable(canceled::countDown) { "result" } })
        assertEquals(1, canceled.count)
    }

    @Test
    fun aBlockThatFailsThrowsItsFailure() {
        assertThrows<IOException> {
            runBlocking { runCancellable(canceled::countDown) { throw IOException("broken") } }
        }
    }

    @Test
    fun cancelingWaitsForTheBlockAndGoesNoFurther() {
        val steps = mutableListOf<String>()
        val running = CountDownLatch(1)
        runBlocking {
            val job =
                launch(Dispatchers.IO) {
                    runCancellable(canceled::countDown) {
                        running.countDown()
                        canceled.await()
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
