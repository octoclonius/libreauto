package io.github.octoclonius.libreauto.privileged.media

import android.content.Context
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.os.IBinder
import android.util.Log
import io.github.octoclonius.libreauto.privileged.api.IOnMediaKeyEventSessionChangedListener
import io.github.octoclonius.libreauto.privileged.containedCall
import io.github.octoclonius.libreauto.privileged.listenerCall
import java.util.concurrent.Executor
import java.util.concurrent.Executors

internal class MediaKeyEventSessions(private val context: Context) {

    companion object {
        private const val TAG = "MediaKeyEventSessions"
    }

    private val manager by lazy { context.getSystemService(MediaSessionManager::class.java) }
    private val executor: Executor = Executors.newSingleThreadExecutor {
        Thread(it, "media-key-event-session")
    }
    private val lock = Any()
    private val registrations = HashMap<IBinder, Registration>()

    val packageName: String
        get() = manager.mediaKeyEventSessionPackageName

    fun add(listener: IOnMediaKeyEventSessionChangedListener) {
        val binder = listener.asBinder()
        synchronized(lock) {
            if (binder in registrations) return
            val registration = Registration(listener)
            binder.linkToDeath(registration, 0)
            try {
                manager.addOnMediaKeyEventSessionChangedListener(executor, registration)
            } catch (e: RuntimeException) {
                binder.unlinkToDeath(registration, 0)
                throw e
            }
            registrations[binder] = registration
        }
        executor.execute {
            containedCall(TAG, "Reporting the current media key event session") {
                listener.report(
                    manager.mediaKeyEventSessionPackageName,
                    manager.mediaKeyEventSession,
                )
            }
        }
        Log.i(TAG, "Reporting the media key event session to the app")
    }

    fun remove(listener: IOnMediaKeyEventSessionChangedListener) {
        val binder = listener.asBinder()
        val registration = synchronized(lock) { registrations.remove(binder) } ?: return
        binder.unlinkToDeath(registration, 0)
        manager.removeOnMediaKeyEventSessionChangedListener(registration)
        Log.i(TAG, "Stopped reporting the media key event session to the app")
    }

    private fun IOnMediaKeyEventSessionChangedListener.report(
        packageName: String,
        sessionToken: MediaSession.Token?,
    ) {
        listenerCall(TAG, "the media key event session of $packageName") {
            onMediaKeyEventSessionChanged(packageName, sessionToken)
        }
    }

    private inner class Registration(private val listener: IOnMediaKeyEventSessionChangedListener) :
        MediaSessionManager.OnMediaKeyEventSessionChangedListener, IBinder.DeathRecipient {

        private var isReplayDropped = false

        override fun onMediaKeyEventSessionChanged(
            packageName: String,
            sessionToken: MediaSession.Token?,
        ) {
            if (!isReplayDropped) {
                isReplayDropped = true
                return
            }
            listener.report(packageName, sessionToken)
        }

        override fun binderDied() {
            val isRegistered =
                synchronized(lock) { registrations.remove(listener.asBinder(), this) }
            if (!isRegistered) return
            Log.w(TAG, "The app died; stopping reporting the media key event session")
            containedCall(TAG, "Removing the media key event session listener of a dead app") {
                manager.removeOnMediaKeyEventSessionChangedListener(this)
            }
        }
    }
}
