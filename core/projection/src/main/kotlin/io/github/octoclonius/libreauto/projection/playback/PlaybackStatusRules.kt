package io.github.octoclonius.libreauto.projection.playback

import android.media.session.PlaybackState
import io.github.octoclonius.libreauto.protocol.playback.MediaPlaybackState

internal data class Track(
    val song: String?,
    val artist: String?,
    val album: String?,
    val durationMillis: Long,
    val artUri: String?,
) {
    val isReportable: Boolean
        get() = !song.isNullOrEmpty() || !artist.isNullOrEmpty()

    val durationSeconds: Int
        get() = seconds(durationMillis)
}

internal fun mediaPlaybackState(state: Int): Int =
    when (state) {
        PlaybackState.STATE_PLAYING -> MediaPlaybackState.PLAYING
        PlaybackState.STATE_PAUSED -> MediaPlaybackState.PAUSED
        else -> MediaPlaybackState.STOPPED
    }

internal fun playbackSeconds(
    positionMillis: Long,
    lastPositionUpdateTime: Long,
    playbackSpeed: Float,
    isPlaying: Boolean,
    now: Long,
): Int {
    if (positionMillis < 0) return 0
    val elapsed =
        if (isPlaying && lastPositionUpdateTime in 1..now) {
            ((now - lastPositionUpdateTime) * playbackSpeed).toLong()
        } else {
            0
        }
    return seconds(positionMillis + elapsed)
}

private fun seconds(millis: Long): Int =
    (millis.coerceAtLeast(0) / 1000).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
