package io.github.octoclonius.libreauto.projection.playback

import android.content.Context
import io.github.octoclonius.libreauto.projection.channel.CarChannel
import io.github.octoclonius.libreauto.projection.channel.ChannelSender
import io.github.octoclonius.libreauto.projection.closeAll
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import kotlinx.coroutines.CoroutineScope

internal class MediaPlaybackStatusChannel(
    context: Context,
    sender: ChannelSender,
    privileged: PrivilegedServiceConnection,
    scope: CoroutineScope,
) : CarChannel(sender, "media playback status") {

    companion object {
        private const val TAG = "MediaPlaybackStatusChannel"
    }

    private val nowPlaying = NowPlaying(context, sender, scope)
    private val mediaKeyEventSession =
        PrivilegedMediaKeyEventSession(privileged, scope, nowPlaying::follow)

    override fun onOpened() {
        mediaKeyEventSession.start()
    }

    override fun close() {
        closeAll(TAG) {
            step("Stopping watching the media key event session") { mediaKeyEventSession.close() }
            step("Stopping following the media session") { nowPlaying.close() }
        }
    }
}
