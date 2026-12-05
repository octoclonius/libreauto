package io.github.octoclonius.libreauto.projection.usb

import io.github.octoclonius.libreauto.projection.CarTransport
import java.util.concurrent.Executor

internal class AccessorySessions<A>(
    private val executor: Executor,
    private val run: (CarTransport) -> Boolean,
    private val stop: (startId: Int) -> Unit,
    private val onTransportLost: () -> Unit,
) {
    private val lock = Any()
    private var current: Session<A>? = null

    fun start(startId: Int, accessory: A, open: (A) -> CarTransport?) {
        val session = Session(startId, accessory)
        synchronized(lock) {
            current?.close()
            current = session
        }
        executor.execute { runSession(session, open) }
    }

    fun detach() {
        synchronized(lock) { current?.close() }
    }

    fun close() {
        synchronized(lock) {
            current?.close()
            current = null
        }
    }

    private fun runSession(session: Session<A>, open: (A) -> CarTransport?) {
        try {
            if (synchronized(lock) { session.isClosed }) return
            val transport = open(session.accessory) ?: return
            val isOpen =
                synchronized(lock) {
                    if (!session.isClosed) session.transport = transport
                    !session.isClosed
                }
            val isLost =
                try {
                    isOpen && run(transport)
                } finally {
                    transport.close()
                }
            if (isLost && synchronized(lock) { !session.isClosed }) onTransportLost()
        } finally {
            synchronized(lock) { if (current === session) current = null }
            stop(session.startId)
        }
    }

    private class Session<A>(val startId: Int, val accessory: A) {
        var isClosed = false
        var transport: CarTransport? = null

        fun close() {
            isClosed = true
            transport?.close()
        }
    }
}
