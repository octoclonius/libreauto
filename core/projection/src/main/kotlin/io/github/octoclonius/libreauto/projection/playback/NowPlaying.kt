package io.github.octoclonius.libreauto.projection.playback

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import io.github.octoclonius.libreauto.projection.channel.ChannelSender
import io.github.octoclonius.libreauto.protocol.playback.MediaPlaybackState
import io.github.octoclonius.libreauto.protocol.playback.MediaPlaybackStatusMessageType
import io.github.octoclonius.libreauto.protocol.playback.mediaPlaybackMetadata
import io.github.octoclonius.libreauto.protocol.playback.mediaPlaybackStatus
import java.io.Closeable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal class NowPlaying(
    private val context: Context,
    private val sender: ChannelSender,
    private val scope: CoroutineScope,
) : Closeable {

    private companion object {
        const val TAG = "NowPlaying"
        const val STATUS_INTERVAL_MILLIS = 1000L
        const val SHUFFLE_MODE = "shuffle_mode"
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var isClosed = false
    private var isReported = false
    private var packageName = ""
    private var sessionToken: MediaSession.Token? = null
    private var followed: Followed? = null
    private var mediaSource = ""
    private var track: Track? = null
    private var sentArt: Bitmap? = null
    private var playbackState: PlaybackState? = null
    private var isShuffle = false
    private var statusJob: Job? = null
    private var artJob: Job? = null

    fun follow(packageName: String, sessionToken: MediaSession.Token?) {
        if (isClosed) return
        if (packageName == this.packageName && sessionToken == this.sessionToken) return
        stopFollowing()
        this.packageName = packageName
        this.sessionToken = sessionToken
        mediaSource = if (packageName.isEmpty()) "" else appLabel(packageName)
        if (sessionToken == null) {
            if (packageName.isEmpty()) {
                Log.i(TAG, "No app receives media keys")
                if (isReported) sendStatus(MediaPlaybackState.STOPPED, 0)
            } else {
                Log.i(TAG, "$packageName receives media keys without a media session")
                sendStatus(MediaPlaybackState.STOPPED, 0)
            }
            return
        }
        val controller = MediaController(context, sessionToken)
        val next = Followed(controller)
        controller.registerCallback(next, mainHandler)
        followed = next
        Log.i(TAG, "Reporting what $packageName plays")
        onMetadataChanged(controller.metadata)
        val state = controller.playbackState
        if (state == null) {
            sendStatus(MediaPlaybackState.STOPPED, 0)
        } else {
            onPlaybackStateChanged(state)
        }
    }

    override fun close() {
        isClosed = true
        stopFollowing()
    }

    private fun stopFollowing() {
        followed?.let { it.controller.unregisterCallback(it) }
        followed = null
        statusJob?.cancel()
        statusJob = null
        artJob?.cancel()
        artJob = null
        track = null
        sentArt = null
        playbackState = null
        isShuffle = false
    }

    private fun onMetadataChanged(metadata: MediaMetadata?) {
        if (metadata == null) return
        val description = metadata.description
        val next =
            Track(
                description.title?.toString(),
                description.subtitle?.toString(),
                description.description?.toString(),
                metadata.getLong(MediaMetadata.METADATA_KEY_DURATION),
                description.iconUri?.toString(),
            )
        if (!next.isReportable) {
            Log.w(TAG, "Left out $packageName's metadata without a title or subtitle")
            return
        }
        val bitmap = description.iconBitmap
        val isNewTrack = next != track
        if (!isNewTrack && bitmap == null) return
        if (isNewTrack) {
            track = next
            sentArt = null
        }
        val previousArt = sentArt
        artJob?.cancel()
        artJob = scope.launch {
            val art = albumArt(context, bitmap, description.iconUri)
            if (!isNewTrack && (art == null || art.sameAs(previousArt))) return@launch
            sentArt = art
            val png = art?.let { albumArtPng(it) }
            sender.send(
                MediaPlaybackStatusMessageType.METADATA,
                mediaPlaybackMetadata(
                    next.song,
                    next.artist,
                    next.album,
                    png,
                    next.durationSeconds,
                ),
            )
            Log.i(
                TAG,
                "Sent the metadata of $packageName's track: ${next.durationSeconds} s, " +
                    "album art ${png?.size ?: 0} bytes",
            )
        }
    }

    private fun onPlaybackStateChanged(state: PlaybackState?) {
        if (state == null) return
        if (state.state != playbackState?.state) {
            Log.i(
                TAG,
                "Reporting $packageName's playback state ${state.state} as the car's " +
                    "${mediaPlaybackState(state.state)}",
            )
        }
        playbackState = state
        isShuffle = isShuffle(state)
        sendPlaybackStatus()
        statusJob?.cancel()
        statusJob =
            if (state.state == PlaybackState.STATE_PLAYING) {
                scope.launch {
                    while (true) {
                        delay(STATUS_INTERVAL_MILLIS)
                        sendPlaybackStatus()
                    }
                }
            } else {
                null
            }
    }

    private fun sendPlaybackStatus() {
        val state = playbackState ?: return
        sendStatus(
            mediaPlaybackState(state.state),
            playbackSeconds(
                state.position,
                state.lastPositionUpdateTime,
                state.playbackSpeed,
                state.state == PlaybackState.STATE_PLAYING,
                SystemClock.elapsedRealtime(),
            ),
        )
    }

    private fun sendStatus(state: Int, playbackSeconds: Int) {
        isReported = true
        sender.send(
            MediaPlaybackStatusMessageType.STATUS,
            mediaPlaybackStatus(state, mediaSource, playbackSeconds, isShuffle),
        )
    }

    private fun isShuffle(state: PlaybackState): Boolean =
        try {
            state.extras?.getBoolean(SHUFFLE_MODE) == true
        } catch (e: RuntimeException) {
            Log.w(
                TAG,
                "Read $packageName's shuffle mode as off: its playback state's extras are unreadable",
                e,
            )
            false
        }

    private fun appLabel(packageName: String): String =
        try {
            val packageManager = context.packageManager
            packageManager.getApplicationInfo(packageName, 0).loadLabel(packageManager).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            Log.w(TAG, "$packageName isn't visible to LibreAuto; the car shows its package name", e)
            packageName
        }

    private inner class Followed(val controller: MediaController) : MediaController.Callback() {

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            scope.launch {
                if (followed === this@Followed) this@NowPlaying.onMetadataChanged(metadata)
            }
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            scope.launch {
                if (followed === this@Followed) this@NowPlaying.onPlaybackStateChanged(state)
            }
        }
    }
}
