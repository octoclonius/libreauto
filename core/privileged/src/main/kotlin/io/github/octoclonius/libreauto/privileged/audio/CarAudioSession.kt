package io.github.octoclonius.libreauto.privileged.audio

import android.content.Context
import android.os.IBinder
import android.os.Looper
import android.os.Parcel
import android.os.ParcelFileDescriptor
import android.util.Log
import io.github.octoclonius.libreauto.privileged.Closer
import io.github.octoclonius.libreauto.privileged.api.AudioInput
import io.github.octoclonius.libreauto.privileged.api.AudioOutput
import io.github.octoclonius.libreauto.privileged.api.IAudioActivityListener
import io.github.octoclonius.libreauto.privileged.api.ICarAudioSession
import io.github.octoclonius.libreauto.privileged.checkAppCaller
import io.github.octoclonius.libreauto.privileged.identityCall
import io.github.octoclonius.libreauto.privileged.reportingCall
import java.io.Closeable

internal class CarAudioSession(
    private val context: Context,
    private val outputs: List<AudioOutput>,
    private val input: AudioInput?,
    private val listener: IAudioActivityListener,
    private val looper: Looper,
    private val appUid: Int,
) : ICarAudioSession.Stub(), Closeable {

    companion object {
        private const val TAG = "CarAudioSession"
    }

    private val lock = Any()
    private val closer = Closer(TAG)
    private var policy: CarAudioPolicy? = null
    private val appDeath = IBinder.DeathRecipient {
        Log.w(TAG, "The app died; stopping the car audio")
        close()
    }

    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        checkAppCaller(TAG, code, appUid)
        return super.onTransact(code, data, reply, flags)
    }

    fun start() {
        synchronized(lock) {
            reportingCall(TAG, "Diverting audio to the car", onFailure = ::closeLocked) {
                val activity = AudioActivityMonitor(context, listener, looper)
                closer.register("Stopping the audio activity monitor", activity::close)
                val registered =
                    CarAudioPolicy.register(
                        context,
                        outputs,
                        input,
                        looper,
                        activity::onFocusChanged,
                    )
                closer.register("Unregistering the car audio policy", registered::close)
                policy = registered
                activity.start(registered::focusStack, input != null)
                val app = listener.asBinder()
                app.linkToDeath(appDeath, 0)
                closer.register("Stopping watching the app") { app.unlinkToDeath(appDeath, 0) }
            }
        }
    }

    override fun getOutputPipes(): Array<ParcelFileDescriptor> =
        synchronized(lock) { policy?.outputPipes.orEmpty().toTypedArray() }

    override fun getInputPipe(): ParcelFileDescriptor? = synchronized(lock) { policy?.inputPipe }

    override fun stop() {
        close()
    }

    override fun close() {
        synchronized(lock) { identityCall(TAG, "Stopping the car audio", ::closeLocked) }
    }

    private fun closeLocked() {
        policy = null
        closer.close()
    }
}
