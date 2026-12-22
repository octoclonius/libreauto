package io.github.octoclonius.libreauto.protocol.playback

import io.github.octoclonius.libreauto.protocol.control.ServiceDiscoveryResponse
import io.github.octoclonius.libreauto.protocol.control.serviceChannel
import okio.ByteString.Companion.toByteString

object MediaPlaybackState {
    const val STOPPED = 1
    const val PLAYING = 2
    const val PAUSED = 3
}

fun mediaPlaybackStatusChannel(response: ServiceDiscoveryResponse): Int? =
    serviceChannel(response) { it.media_playback_status_service != null }

fun mediaPlaybackStatus(
    state: Int,
    mediaSource: String,
    playbackSeconds: Int,
    isShuffle: Boolean,
): ByteArray =
    MediaPlaybackStatus(
            state = state,
            media_source = mediaSource,
            playback_seconds = playbackSeconds,
            shuffle = isShuffle,
            repeat = false,
            repeat_one = false,
        )
        .encode()

fun mediaPlaybackMetadata(
    song: String?,
    artist: String?,
    album: String?,
    albumArt: ByteArray?,
    durationSeconds: Int,
): ByteArray =
    MediaPlaybackMetadata(
            song = song,
            artist = artist,
            album = album,
            album_art = albumArt?.toByteString(),
            duration_seconds = durationSeconds,
            rating = 0,
        )
        .encode()
