package io.github.octoclonius.libreauto.projection.playback

import android.content.Context
import io.github.octoclonius.libreauto.projection.channel.CarChannel
import io.github.octoclonius.libreauto.projection.channel.ChannelSender
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

internal class MediaPlaybackStatusChannel(
    context: Context,
    sender: ChannelSender,
    private val privileged: PrivilegedServiceConnection,
    private val scope: CoroutineScope,
) : CarChannel(sender, "media playback status") {

    private val nowPlaying = NowPlaying(context, sender, scope)

    override fun onOpened() {
        scope.launch { mediaKeyEventSessions(privileged).collectLatest(nowPlaying::follow) }
    }
}
