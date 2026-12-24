package io.github.octoclonius.libreauto.projection.playback

import android.media.session.MediaSession
import android.util.Log
import io.github.octoclonius.libreauto.privileged.api.IOnMediaKeyEventSessionChangedListener
import io.github.octoclonius.libreauto.privileged.api.IPrivilegedService
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.privileged.call
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal class PrivilegedMediaKeyEventSession(
    private val privileged: PrivilegedServiceConnection,
    private val scope: CoroutineScope,
    private val onChanged: (packageName: String, sessionToken: MediaSession.Token?) -> Unit,
) {

    companion object {
        private const val TAG = "PrivilegedMediaKeyEventSession"
    }

    private var followJob: Job? = null
    private var current: IPrivilegedService? = null
    private val listener =
        object : IOnMediaKeyEventSessionChangedListener.Stub() {
            override fun onMediaKeyEventSessionChanged(
                packageName: String,
                sessionToken: MediaSession.Token?,
            ) {
                scope.launch { onChanged(packageName, sessionToken) }
            }
        }

    fun start() {
        followJob = scope.launch { privileged.service.collect(::follow) }
    }

    fun close() {
        followJob?.cancel()
        followJob = null
        stop()
    }

    private fun follow(service: IPrivilegedService?) {
        stop()
        if (service == null) {
            Log.i(
                TAG,
                "No updates of the media key event session while the privileged service isn't running",
            )
            return
        }
        service.call("watch the media key event session") {
            it.addOnMediaKeyEventSessionChangedListener(listener)
        } ?: return
        current = service
    }

    private fun stop() {
        current?.call("stop watching the media key event session") {
            it.removeOnMediaKeyEventSessionChangedListener(listener)
        }
        current = null
    }
}
