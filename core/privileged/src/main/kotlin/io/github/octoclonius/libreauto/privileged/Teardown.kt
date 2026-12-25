package io.github.octoclonius.libreauto.privileged

import android.util.Log
import java.io.Closeable

internal class Teardown(private val onFailure: (action: String, cause: Throwable) -> Unit) {

    fun step(action: String, close: () -> Unit) {
        try {
            close()
        } catch (e: Throwable) {
            onFailure(action, e.containedFailure())
        }
    }
}

internal fun closeAll(tag: String, steps: Teardown.() -> Unit) {
    closeAll({ action, cause -> Log.e(tag, "$action failed", cause) }, steps)
}

internal fun closeAll(
    onFailure: (action: String, cause: Throwable) -> Unit,
    steps: Teardown.() -> Unit,
) {
    Teardown(onFailure).steps()
}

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
