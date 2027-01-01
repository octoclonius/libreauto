package io.github.octoclonius.libreauto.projection.playback

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import io.github.octoclonius.libreauto.projection.channel.ChannelSender
import io.github.octoclonius.libreauto.protocol.playback.MediaPlaybackStatusMessageId
import io.github.octoclonius.libreauto.protocol.playback.MediaPlaybackStatusState
import io.github.octoclonius.libreauto.protocol.playback.mediaPlaybackMetadata
import io.github.octoclonius.libreauto.protocol.playback.mediaPlaybackStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class NowPlaying(
    private val context: Context,
    private val sender: ChannelSender,
    private val scope: CoroutineScope,
) {

    companion object {
        private const val TAG = "NowPlaying"
        private const val SHUFFLE_MODE = "shuffle_mode"
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private var isReported = false

    suspend fun follow(session: MediaKeyEventSession) {
        val packageName = session.packageName
        val mediaSource = if (packageName.isEmpty()) "" else appLabel(packageName)
        if (session.token == null) {
            if (packageName.isEmpty()) {
                Log.i(TAG, "No app receives media keys")
                if (isReported) sendStopped(mediaSource)
            } else {
                Log.i(TAG, "$packageName receives media keys without a media session")
                sendStopped(mediaSource)
            }
            return
        }
        val controller = MediaController(context, session.token)
        val changes = MediaControllerChanges()
        controller.registerCallback(changes, mainHandler)
        try {
            changes.playbackState.compareAndSet(null, controller.playbackState)
            Log.i(TAG, "Following $packageName's media session")
            changes.playbackInfo
                .map { isRemote(controller.playbackInfo) }
                .distinctUntilChanged()
                .collectLatest { isRemote ->
                    if (isRemote) {
                        Log.i(
                            TAG,
                            "$packageName plays on another device; the car gets nothing meanwhile",
                        )
                    } else {
                        report(packageName, mediaSource, controller, changes)
                    }
                }
        } finally {
            controller.unregisterCallback(changes)
        }
    }

    private suspend fun report(
        packageName: String,
        mediaSource: String,
        controller: MediaController,
        changes: MediaControllerChanges,
    ) {
        coroutineScope {
            launch { reportTracks(packageName, changes.metadata.map { controller.metadata }) }
            launch { reportPlayback(packageName, mediaSource, changes.playbackState) }
        }
    }

    private suspend fun reportTracks(packageName: String, metadata: Flow<MediaMetadata?>) {
        var sentTrack: Track? = null
        var sentArt: Bitmap? = null
        metadata
            .filterNotNull()
            .map(::trackUpdate)
            .filter { update ->
                update.track.isReportable.also {
                    if (!it) {
                        Log.w(
                            TAG,
                            "Left out $packageName's metadata without a title or subtitle",
                        )
                    }
                }
            }
            .distinctUntilChanged { old, new -> new.track == old.track && new.bitmap == null }
            .collectLatest { (track, bitmap) ->
                val art =
                    scope.async { albumArt(context, bitmap, track.artUri?.let(Uri::parse)) }.await()
                if (track == sentTrack && (art == null || art.sameAs(sentArt))) return@collectLatest
                val png = art?.let { albumArtPng(it) }
                sentTrack = track
                sentArt = art
                sender.send(
                    MediaPlaybackStatusMessageId.METADATA,
                    mediaPlaybackMetadata(
                        track.song,
                        track.artist,
                        track.album,
                        png,
                        track.durationSeconds,
                    ),
                )
                Log.i(
                    TAG,
                    "Sent the metadata of $packageName's track: ${track.durationSeconds} s, " +
                        "album art ${png?.size ?: 0} bytes",
                )
            }
    }

    private suspend fun reportPlayback(
        packageName: String,
        mediaSource: String,
        states: Flow<PlaybackState?>,
    ) {
        var reportedState: Int? = null
        states.collectLatest { state ->
            if (state == null) {
                sendStopped(mediaSource)
                return@collectLatest
            }
            val carState = mediaPlaybackState(state.state)
            if (state.state != reportedState) {
                Log.i(
                    TAG,
                    "Reporting $packageName's playback state ${state.state} as the car's $carState",
                )
            }
            reportedState = state.state
            val isShuffle = isShuffle(packageName, state)
            val isPlaying = state.state == PlaybackState.STATE_PLAYING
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
                sendStatus(mediaSource, carState, seconds, isShuffle)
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

    private fun sendStopped(mediaSource: String) {
        sendStatus(
            mediaSource,
            MediaPlaybackStatusState.STOPPED,
            playbackSeconds = 0,
            isShuffle = false,
        )
    }

    private fun sendStatus(
        mediaSource: String,
        state: Int,
        playbackSeconds: Int,
        isShuffle: Boolean,
    ) {
        isReported = true
        sender.send(
            MediaPlaybackStatusMessageId.STATUS,
            mediaPlaybackStatus(state, mediaSource, playbackSeconds, isShuffle),
        )
    }

    private fun isShuffle(packageName: String, state: PlaybackState): Boolean =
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
}

private class MediaControllerChanges : MediaController.Callback() {
    val metadata = MutableStateFlow(0)
    val playbackInfo = MutableStateFlow(0)
    val playbackState = MutableStateFlow<PlaybackState?>(null)

    override fun onMetadataChanged(metadata: MediaMetadata?) {
        this.metadata.update { it + 1 }
    }

    override fun onPlaybackStateChanged(state: PlaybackState?) {
        playbackState.value = state
    }

    override fun onAudioInfoChanged(info: MediaController.PlaybackInfo) {
        playbackInfo.update { it + 1 }
    }
}

private data class TrackUpdate(val track: Track, val bitmap: Bitmap?)

private fun trackUpdate(metadata: MediaMetadata): TrackUpdate {
    val description = metadata.description
    return TrackUpdate(
        Track(
            description.title?.toString(),
            description.subtitle?.toString(),
            description.description?.toString(),
            metadata.getLong(MediaMetadata.METADATA_KEY_DURATION),
            description.iconUri?.toString(),
        ),
        description.iconBitmap,
    )
}

private fun isRemote(info: MediaController.PlaybackInfo?): Boolean =
    info?.playbackType == MediaController.PlaybackInfo.PLAYBACK_TYPE_REMOTE
