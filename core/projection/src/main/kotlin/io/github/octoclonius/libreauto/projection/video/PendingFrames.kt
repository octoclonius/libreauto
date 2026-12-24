package io.github.octoclonius.libreauto.projection.video

internal class PendingFrames(private val max: Int) {

    private val drawn = ArrayDeque<Long>()

    val hasRoom: Boolean
        get() = drawn.size < max

    fun onDrawn(presentationTimeUs: Long) {
        drawn.addLast(presentationTimeUs)
    }

    fun onSent(presentationTimeUs: Long) {
        while (drawn.firstOrNull()?.let { it <= presentationTimeUs } == true) drawn.removeFirst()
    }

    fun clear() {
        drawn.clear()
    }
}
