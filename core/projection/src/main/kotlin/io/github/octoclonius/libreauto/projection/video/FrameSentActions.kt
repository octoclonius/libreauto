package io.github.octoclonius.libreauto.projection.video

internal class FrameSentActions {

    private val lock = Any()
    private val pending = ArrayDeque<Pair<Long, () -> Unit>>()
    private var lastSentTimeUs: Long? = null
    private var isClosed = false

    fun afterFrame(presentationTimeUs: Long, action: () -> Unit) {
        synchronized(lock) {
            val sent = lastSentTimeUs
            if (isClosed || (sent != null && sent >= presentationTimeUs)) {
                action()
            } else {
                pending.addLast(presentationTimeUs to action)
            }
        }
    }

    fun onFrameSent(presentationTimeUs: Long) {
        synchronized(lock) {
            lastSentTimeUs = presentationTimeUs
            while (pending.firstOrNull()?.let { it.first <= presentationTimeUs } == true) {
                pending.removeFirst().second()
            }
        }
    }

    fun close() {
        synchronized(lock) {
            isClosed = true
            while (pending.isNotEmpty()) pending.removeFirst().second()
        }
    }
}
