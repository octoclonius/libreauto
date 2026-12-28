package io.github.octoclonius.libreauto.privileged

import io.github.octoclonius.libreauto.teardown.closeAll
import java.io.Closeable

internal class Closer(private val tag: String) : Closeable {

    private val steps = ArrayDeque<Pair<String, () -> Unit>>()

    fun register(action: String, close: () -> Unit) {
        steps.addLast(action to close)
    }

    override fun close() {
        closeAll(tag) {
            while (steps.isNotEmpty()) {
                val (action, close) = steps.removeLast()
                step(action, close)
            }
        }
    }
}

internal inline fun <T> closingOnFailure(tag: String, create: (Closer) -> T): T {
    val closer = Closer(tag)
    try {
        return create(closer)
    } catch (e: Throwable) {
        closer.close()
        throw e
    }
}
