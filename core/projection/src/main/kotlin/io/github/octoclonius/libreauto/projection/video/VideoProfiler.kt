package io.github.octoclonius.libreauto.projection.video

import io.github.octoclonius.libreauto.projection.display.CarLayout

internal interface VideoProfiler {
    fun onStart(session: Int, layout: CarLayout, encoder: String, bitRate: Int) {}

    fun onDrawn(presentationNanos: Long) {}

    fun onEncoded(presentationTimeUs: Long, size: Int, isKeyFrame: Boolean) {}

    fun onPermitted(presentationTimeUs: Long) {}

    fun onSent(presentationTimeUs: Long) {}

    fun onAcknowledged(session: Int, count: Int) {}

    fun onStop(session: Int) {}
}

internal object NoVideoProfiler : VideoProfiler
