package io.github.octoclonius.libreauto.privileged.audio

import android.content.Context
import android.os.HandlerThread
import android.os.Parcel
import android.os.ParcelFileDescriptor
import io.github.octoclonius.libreauto.privileged.Closer
import io.github.octoclonius.libreauto.privileged.api.AudioInput
import io.github.octoclonius.libreauto.privileged.api.AudioOutput
import io.github.octoclonius.libreauto.privileged.api.IAudioActivityListener
import io.github.octoclonius.libreauto.privileged.api.ICarAudioSession
import io.github.octoclonius.libreauto.privileged.checkAppCaller
import io.github.octoclonius.libreauto.privileged.closingOnFailure
import io.github.octoclonius.libreauto.privileged.identityCall
import io.github.octoclonius.libreauto.privileged.reportingCall
import java.io.Closeable

internal class CarAudioSession
private constructor(
    private val closer: Closer,
    private val policy: CarAudioPolicy,
    private val appUid: Int,
) : ICarAudioSession.Stub(), Closeable {

    companion object {
        private const val TAG = "CarAudioSession"

        fun start(
            context: Context,
            outputs: List<AudioOutput>,
            input: AudioInput?,
            listener: IAudioActivityListener,
            appUid: Int,
        ): CarAudioSession =
            reportingCall(TAG, "Diverting audio to the car") {
                closingOnFailure(TAG) { closer ->
                    val thread = HandlerThread("car-audio").apply { start() }
                    closer.register("Stopping the audio thread") {
                        thread.quit()
                        thread.join()
                    }
                    val activity = AudioActivityMonitor(context, listener, thread.looper)
                    closer.register("Stopping the audio activity monitor", activity::close)
                    val policy =
                        CarAudioPolicy.register(
                            context,
                            outputs,
                            input,
                            thread.looper,
                            activity::onFocusChanged,
                        )
                    closer.register("Unregistering the car audio policy", policy::close)
                    activity.start(policy::focusStack)
                    CarAudioSession(closer, policy, appUid)
                }
            }
    }

    private val lock = Any()

    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        checkAppCaller(TAG, code, appUid)
        return super.onTransact(code, data, reply, flags)
    }

    override fun takeOutputPipes(): Array<ParcelFileDescriptor> = policy.outputPipes.toTypedArray()

    override fun takeInputPipe(): ParcelFileDescriptor? = policy.inputPipe

    override fun stop() {
        close()
    }

    override fun close() {
        synchronized(lock) { identityCall(TAG, "Stopping the car audio", closer::close) }
    }
}
