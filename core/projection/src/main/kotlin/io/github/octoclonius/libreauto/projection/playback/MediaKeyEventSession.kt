package io.github.octoclonius.libreauto.projection.playback

import android.media.session.MediaSession
import io.github.octoclonius.libreauto.privileged.api.IOnMediaKeyEventSessionChangedListener
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.privileged.call
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

internal data class MediaKeyEventSession(val packageName: String, val token: MediaSession.Token?)

internal fun mediaKeyEventSessions(
    privileged: PrivilegedServiceConnection
): Flow<MediaKeyEventSession> = channelFlow {
    val listener =
        object : IOnMediaKeyEventSessionChangedListener.Stub() {
            override fun onMediaKeyEventSessionChanged(
                packageName: String,
                sessionToken: MediaSession.Token?,
            ) {
                trySend(MediaKeyEventSession(packageName, sessionToken))
            }
        }
    privileged.whileRunning("updates of the media key event session") { service ->
        service.call("watch the media key event session") {
            it.addOnMediaKeyEventSessionChangedListener(listener)
        } ?: return@whileRunning
        try {
            awaitCancellation()
        } finally {
            service.call("stop watching the media key event session") {
                it.removeOnMediaKeyEventSessionChangedListener(listener)
            }
        }
    }
}
    .conflate()
    .distinctUntilChanged()
