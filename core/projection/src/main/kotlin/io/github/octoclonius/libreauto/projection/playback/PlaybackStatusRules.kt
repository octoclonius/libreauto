package io.github.octoclonius.libreauto.projection.playback

import android.media.session.PlaybackState
import io.github.octoclonius.libreauto.protocol.playback.MediaPlaybackStatusState
import java.util.concurrent.TimeUnit

private const val STATUS_INTERVAL_MILLIS = 1000L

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
        PlaybackState.STATE_PLAYING -> MediaPlaybackStatusState.PLAYING
        PlaybackState.STATE_PAUSED -> MediaPlaybackStatusState.PAUSED
        else -> MediaPlaybackStatusState.STOPPED
    }

internal fun playbackSeconds(
    positionMillis: Long,
    lastPositionUpdateMillis: Long,
    playbackSpeed: Float,
    isPlaying: Boolean,
    nowMillis: Long,
): Int {
    if (positionMillis == PlaybackState.PLAYBACK_POSITION_UNKNOWN) return 0
    val elapsed =
        if (isPlaying && lastPositionUpdateMillis in 1..nowMillis) {
            ((nowMillis - lastPositionUpdateMillis) * playbackSpeed).toLong()
        } else {
            0
        }
    return seconds(positionMillis + elapsed)
}

internal fun millisToNextStatus(
    positionMillis: Long,
    lastPositionUpdateMillis: Long,
    playbackSpeed: Float,
    nowMillis: Long,
): Long {
    val millisIntoSecond =
        if (playbackSpeed > 0) {
            (positionMillis % STATUS_INTERVAL_MILLIS / playbackSpeed).toLong()
        } else {
            0
        }
    return STATUS_INTERVAL_MILLIS -
        (nowMillis - lastPositionUpdateMillis + millisIntoSecond).mod(STATUS_INTERVAL_MILLIS)
}

private fun seconds(millis: Long): Int =
    TimeUnit.MILLISECONDS.toSeconds(millis.coerceAtLeast(0))
        .coerceAtMost(Int.MAX_VALUE.toLong())
        .toInt()
