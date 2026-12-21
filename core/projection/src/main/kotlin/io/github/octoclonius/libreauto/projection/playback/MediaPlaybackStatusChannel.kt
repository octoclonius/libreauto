package io.github.octoclonius.libreauto.projection.playback

import android.content.Context
import android.util.Log
import io.github.octoclonius.libreauto.projection.channel.CarChannel
import io.github.octoclonius.libreauto.projection.channel.ChannelSender
import io.github.octoclonius.libreauto.projection.channel.isChannelOpened
import io.github.octoclonius.libreauto.projection.closeAll
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.protocol.ChannelMessage
import io.github.octoclonius.libreauto.protocol.control.MessageType
import kotlinx.coroutines.CoroutineScope

internal class MediaPlaybackStatusChannel(
    context: Context,
    private val sender: ChannelSender,
    privileged: PrivilegedServiceConnection,
    scope: CoroutineScope,
) : CarChannel {

    private companion object {
        const val TAG = "MediaPlaybackStatusChannel"
    }

    private val nowPlaying = NowPlaying(context, sender, scope)
    private val mediaKeyEventSession =
        PrivilegedMediaKeyEventSession(privileged, scope, nowPlaying::follow)
    private var isOpen = false

    override val channel: Int
        get() = sender.channel

    override fun open() {
        Log.i(TAG, "Opening the media playback status channel $channel")
        sender.sendOpenRequest()
    }

    override fun onMessage(message: ChannelMessage): Boolean {
        if (message.type != MessageType.CHANNEL_OPEN_RESPONSE) return false
        if (isChannelOpened(TAG, message, "media playback status") && !isOpen) {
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
