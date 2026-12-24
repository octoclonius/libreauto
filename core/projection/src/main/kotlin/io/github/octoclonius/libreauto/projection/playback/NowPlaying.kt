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

    companion object {
        private const val TAG = "NowPlaying"
        private const val SHUFFLE_MODE = "shuffle_mode"
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var isClosed = false
    private var isReported = false
    private var packageName = ""
    private var sessionToken: MediaSession.Token? = null
    private var followed: Followed? = null
    private var mediaSource = ""
    private var isRemote = false
    private var track: Track? = null
    private var sentTrack: Track? = null
    private var sentArt: Bitmap? = null
    private var reportedState: Int? = null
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
                if (isReported) sendStopped()
            } else {
                Log.i(TAG, "$packageName receives media keys without a media session")
                sendStopped()
            }
            return
        }
        val controller = MediaController(context, sessionToken)
        val next = Followed(controller)
        controller.registerCallback(next, mainHandler)
        followed = next
        isRemote = isRemote(controller.playbackInfo)
        Log.i(TAG, "Following $packageName's media session")
        report(controller)
    }

    override fun close() {
        isClosed = true
        stopFollowing()
    }

    private fun stopFollowing() {
        followed?.let { it.controller.unregisterCallback(it) }
        followed = null
        isRemote = false
        stopReporting()
    }

    private fun report(controller: MediaController) {
        if (isRemote) {
            Log.i(TAG, "$packageName plays on another device; the car gets nothing meanwhile")
            return
        }
        onMetadataChanged(controller.metadata)
        val state = controller.playbackState
        if (state == null) sendStopped() else onPlaybackStateChanged(state)
    }

    private fun stopReporting() {
        statusJob?.cancel()
        statusJob = null
        artJob?.cancel()
        artJob = null
        track = null
        sentTrack = null
        sentArt = null
        reportedState = null
    }

    private fun onMetadataChanged(metadata: MediaMetadata?) {
        if (metadata == null || isRemote) return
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
        if (next == track && bitmap == null) return
        track = next
        artJob?.cancel()
        artJob = scope.launch {
            val art = albumArt(context, bitmap, description.iconUri)
            if (next == sentTrack && (art == null || art.sameAs(sentArt))) return@launch
            val png = art?.let { albumArtPng(it) }
            sentTrack = next
            sentArt = art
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
        if (state == null || isRemote) return
        val carState = mediaPlaybackState(state.state)
        if (state.state != reportedState) {
            Log.i(
                TAG,
                "Reporting $packageName's playback state ${state.state} as the car's $carState",
            )
        }
        reportedState = state.state
        val isShuffle = isShuffle(state)
        val isPlaying = state.state == PlaybackState.STATE_PLAYING
        statusJob?.cancel()
        statusJob = scope.launch {
            do {
                val nowMillis = SystemClock.elapsedRealtime()
                val seconds =
                    playbackSeconds(
                        state.position,
                        state.lastPositionUpdateTime,
                        state.playbackSpeed,
                        isPlaying,
                        nowMillis,
                    )
                sendStatus(carState, seconds, isShuffle)
                delay(
                    millisToNextStatus(
                        state.position,
                        state.lastPositionUpdateTime,
                        state.playbackSpeed,
                        nowMillis,
                    )
                )
            } while (isPlaying)
        }
    }

    private fun sendStopped() {
        sendStatus(MediaPlaybackState.STOPPED, playbackSeconds = 0, isShuffle = false)
    }

    private fun sendStatus(state: Int, playbackSeconds: Int, isShuffle: Boolean) {
        isReported = true
        sender.send(
            MediaPlaybackStatusMessageType.STATUS,
            mediaPlaybackStatus(state, mediaSource, playbackSeconds, isShuffle),
        )
    }

    private fun onPlaybackInfoChanged(
        controller: MediaController,
        info: MediaController.PlaybackInfo,
    ) {
        val isRemote = isRemote(info)
        if (isRemote == this.isRemote) return
        this.isRemote = isRemote
        stopReporting()
        if (!isRemote) Log.i(TAG, "$packageName plays on the phone again")
        report(controller)
    }

    private fun isRemote(info: MediaController.PlaybackInfo?): Boolean =
        info?.playbackType == MediaController.PlaybackInfo.PLAYBACK_TYPE_REMOTE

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
            onFollowedSession { this@NowPlaying.onMetadataChanged(metadata) }
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            onFollowedSession { this@NowPlaying.onPlaybackStateChanged(state) }
        }

        override fun onAudioInfoChanged(info: MediaController.PlaybackInfo) {
            onFollowedSession { onPlaybackInfoChanged(controller, info) }
        }

        private fun onFollowedSession(action: () -> Unit) {
            scope.launch { if (followed === this@Followed) action() }
        }
    }
}
