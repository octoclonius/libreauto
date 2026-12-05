package io.github.octoclonius.libreauto.projection.usb

import io.github.octoclonius.libreauto.projection.CarTransport
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.Executor
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class AccessorySessionsTest {

    private class QueueExecutor : Executor {
        private val tasks = ArrayDeque<Runnable>()

        override fun execute(command: Runnable) {
            tasks.addLast(command)
        }

        fun runNext() = tasks.removeFirst().run()
    }

    private class FakeTransport(
        private val isLost: Boolean = false,
        private val during: () -> Unit = {},
    ) : CarTransport {
        override val input: InputStream = InputStream.nullInputStream()
        override val output: OutputStream = OutputStream.nullOutputStream()
        var runs = 0
        var isClosed = false
        var wasClosedWhileRunning = false

        fun run(): Boolean {
            runs++
            during()
            wasClosedWhileRunning = isClosed
            return isLost
        }

        override fun close() {
            isClosed = true
        }
    }

    private val executor = QueueExecutor()
    private val stops = mutableListOf<Int>()
    private var transportsLost = 0
    private val sessions =
        AccessorySessions<String>(
            executor,
            { (it as FakeTransport).run() },
            { stops += it },
            { transportsLost++ },
        )

    @Test
    fun aSessionRunsItsTransportAndStopsWithItsStartId() {
        val transport = FakeTransport()
        sessions.start(1, "car") { transport }
        executor.runNext()
        assertEquals(1, transport.runs)
        assertTrue(transport.isClosed)
        assertEquals(listOf(1), stops)
    }

    @Test
    fun aTransportThatDoesNotOpenStopsWithItsStartId() {
        sessions.start(1, "car") { null }
        executor.runNext()
        assertEquals(listOf(1), stops)
    }

    @Test
    fun aNewSessionClosesTheRunningOneAndEachStopsWithItsOwnStartId() {
        val second = FakeTransport()
        val first = FakeTransport(during = { sessions.start(2, "car") { second } })
        sessions.start(1, "car") { first }
        executor.runNext()
        assertTrue(first.wasClosedWhileRunning)
        assertEquals(listOf(1), stops)
        executor.runNext()
        assertEquals(1, second.runs)
        assertEquals(listOf(1, 2), stops)
    }

    @Test
    fun aSessionReplacedBeforeItRunsNeverOpens() {
        val first = FakeTransport()
        sessions.start(1, "car") { first }
        sessions.start(2, "car") { FakeTransport() }
        executor.runNext()
        assertEquals(0, first.runs)
        assertFalse(first.isClosed)
        assertEquals(listOf(1), stops)
        executor.runNext()
        assertEquals(listOf(1, 2), stops)
    }

    @Test
    fun detachingClosesTheRunningSession() {
        val transport = FakeTransport(during = { sessions.detach() })
        sessions.start(1, "car") { transport }
        executor.runNext()
        assertTrue(transport.wasClosedWhileRunning)
        assertEquals(listOf(1), stops)
    }

    @Test
    fun aDetachAfterTheSessionEndedDoesNotCloseTheNextOne() {
        sessions.start(1, "car") { FakeTransport() }
        executor.runNext()
        sessions.detach()
        val transport = FakeTransport()
        sessions.start(2, "car") { transport }
        executor.runNext()
        assertFalse(transport.wasClosedWhileRunning)
        assertEquals(listOf(1, 2), stops)
    }

    @Test
    fun closingClosesTheRunningSession() {
        val transport = FakeTransport(during = { sessions.close() })
        sessions.start(1, "car") { transport }
        executor.runNext()
        assertTrue(transport.wasClosedWhileRunning)
        assertEquals(listOf(1), stops)
    }

    @Test
    fun aTransportLostOnItsOwnIsReported() {
        sessions.start(1, "car") { FakeTransport(isLost = true) }
        executor.runNext()
        assertEquals(1, transportsLost)
        assertEquals(listOf(1), stops)
    }

    @Test
    fun aTransportThatEndsWithoutBeingLostIsNotReported() {
        sessions.start(1, "car") { FakeTransport(isLost = false) }
        executor.runNext()
        assertEquals(0, transportsLost)
    }

    @Test
    fun aTransportClosedByUsIsNotReportedEvenIfItsReadFailed() {
        val detached = FakeTransport(isLost = true, during = { sessions.detach() })
        sessions.start(1, "car") { detached }
        executor.runNext()
        val replaced =
            FakeTransport(isLost = true, during = { sessions.start(3, "car") { FakeTransport() } })
        sessions.start(2, "car") { replaced }
        executor.runNext()
        assertEquals(0, transportsLost)
    }
}
