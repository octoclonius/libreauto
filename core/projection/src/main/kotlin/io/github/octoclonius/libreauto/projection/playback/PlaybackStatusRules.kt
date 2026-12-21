package io.github.octoclonius.libreauto.projection.playback

import android.media.session.PlaybackState
import io.github.octoclonius.libreauto.protocol.playback.MediaPlaybackState
import java.util.concurrent.TimeUnit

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
    if (positionMillis == PlaybackState.PLAYBACK_POSITION_UNKNOWN) return 0
    val elapsed =
        if (isPlaying && lastPositionUpdateTime in 1..now) {
            ((now - lastPositionUpdateTime) * playbackSpeed).toLong()
        } else {
            0
        }
    return seconds(positionMillis + elapsed)
}

private fun seconds(millis: Long): Int =
    TimeUnit.MILLISECONDS.toSeconds(millis.coerceAtLeast(0))
        .coerceAtMost(Int.MAX_VALUE.toLong())
        .toInt()
