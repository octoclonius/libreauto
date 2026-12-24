package io.github.octoclonius.libreauto.projection.playback

import android.content.Context
import io.github.octoclonius.libreauto.projection.channel.CarChannel
import io.github.octoclonius.libreauto.projection.channel.ChannelSender
import io.github.octoclonius.libreauto.projection.closeAll
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.protocol.ChannelMessage
import io.github.octoclonius.libreauto.protocol.control.ControlMessageType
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
    private var isOpen = false

    override fun onMessage(message: ChannelMessage): Boolean {
        if (message.type != ControlMessageType.CHANNEL_OPEN_RESPONSE) return false
        if (isOpenedBy(message) && !isOpen) {
            isOpen = true
            mediaKeyEventSession.start()
        }
        return true
    }

    override fun close() {
        closeAll(TAG) {
            step("Stopping watching the media key event session") { mediaKeyEventSession.close() }
            step("Stopping following the media session") { nowPlaying.close() }
        }
    }
}
