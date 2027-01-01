package io.github.octoclonius.libreauto.privileged.media

import android.content.Context
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.os.IBinder
import android.os.UserHandle
import android.util.Log
import io.github.octoclonius.libreauto.privileged.api.IOnMediaKeyEventSessionChangedListener
import io.github.octoclonius.libreauto.privileged.api.MediaKeyEventApp
import io.github.octoclonius.libreauto.privileged.containedCall
import io.github.octoclonius.libreauto.privileged.listenerCall
import java.util.concurrent.Executor
import java.util.concurrent.Executors

internal class MediaKeyEventSessions(context: Context) {

    companion object {
        private const val TAG = "MediaKeyEventSessions"
    }

    private val manager = context.getSystemService(MediaSessionManager::class.java)
    private val executor: Executor = Executors.newSingleThreadExecutor {
        Thread(it, "media-key-event-session")
    }

    val app: MediaKeyEventApp?
        get() =
            manager.mediaKeyEventSessionPackageName
                .ifEmpty { null }
                ?.let {
                    val uid = manager.mediaKeyEventSession?.uid
                    MediaKeyEventApp(it, uid?.let(UserHandle::getUserHandleForUid))
                }

    fun add(listener: IOnMediaKeyEventSessionChangedListener) {
        manager.addOnMediaKeyEventSessionChangedListener(
            executor,
            Registration(listener.asBinder(), manager),
        )
        Log.i(TAG, "Reporting the media key event session to the app")
    }

    fun remove(listener: IOnMediaKeyEventSessionChangedListener) {
        manager.removeOnMediaKeyEventSessionChangedListener(
            Registration(listener.asBinder(), manager)
        )
        Log.i(TAG, "Stopped reporting the media key event session to the app")
    }

    private data class Registration(
        private val app: IBinder,
        private val manager: MediaSessionManager,
    ) : MediaSessionManager.OnMediaKeyEventSessionChangedListener {

        override fun onMediaKeyEventSessionChanged(
            packageName: String,
            sessionToken: MediaSession.Token?,
        ) {
            containedCall(TAG, "Reporting the media key event session") {
                val current = manager.mediaKeyEventSessionPackageName
                val token = manager.mediaKeyEventSession
                listenerCall(TAG, "the media key event session of $current") {
                    IOnMediaKeyEventSessionChangedListener.Stub.asInterface(app)
                        .onMediaKeyEventSessionChanged(current, token)
                }
            }
        }
    }
}
