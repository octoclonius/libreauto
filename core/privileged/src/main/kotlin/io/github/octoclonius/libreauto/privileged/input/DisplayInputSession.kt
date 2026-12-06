package io.github.octoclonius.libreauto.privileged.input

import android.os.IBinder
import android.os.Parcel
import android.util.Log
import android.view.InputDevice
import android.view.MotionEvent
import io.github.octoclonius.libreauto.privileged.api.IDisplayInputSession
import io.github.octoclonius.libreauto.privileged.checkAppCaller
import io.github.octoclonius.libreauto.privileged.checkedCall
import io.github.octoclonius.libreauto.privileged.identityCall
import io.github.octoclonius.libreauto.privileged.reportingCall
import java.io.Closeable
import java.util.concurrent.TimeUnit

internal class DisplayInputSession
private constructor(
    private val injector: InputInjector,
    private val displayId: Int,
    private val targetUid: Int,
    private val appUid: Int,
    private val app: IBinder,
) : IDisplayInputSession.Stub(), Closeable {

    companion object {
        private const val TAG = "DisplayInputSession"

        fun create(
            injector: InputInjector,
            displayId: Int,
            targetUid: Int,
            appUid: Int,
            app: IBinder,
        ): DisplayInputSession {
            val session = DisplayInputSession(injector, displayId, targetUid, appUid, app)
            reportingCall(TAG, "Watching the app", onFailure = session::close) {
                session.watchApp()
            }
            return session
        }
    }

    private val lock = Any()
    private var isClosed = false
    private var isWatchingApp = false
    private var downTimeMillis = 0L
    private val appDeath = IBinder.DeathRecipient {
        Log.w(TAG, "The app died; releasing the input session of display $displayId")
        close()
    }

    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        checkAppCaller(TAG, code, appUid)
        return super.onTransact(code, data, reply, flags)
    }

    override fun sendTouch(
        eventTimeNanos: Long,
        action: Int,
        actionIndex: Int,
        pointerIds: IntArray,
        xs: IntArray,
        ys: IntArray,
    ) {
        synchronized(lock) {
            val sending = "Sending a touch to display $displayId"
            if (isClosed) {
                Log.w(TAG, "$sending refused: the input session is released")
                return
            }
            checkedCall(
                TAG,
                sending,
                touchRequestError(eventTimeNanos, action, actionIndex, pointerIds, xs, ys),
            ) {
                val eventTimeMillis = TimeUnit.NANOSECONDS.toMillis(eventTimeNanos)
                if (action == MotionEvent.ACTION_DOWN) downTimeMillis = eventTimeMillis
                val event =
                    MotionEvent.obtain(
                        downTimeMillis,
                        eventTimeMillis,
                        motionAction(action, actionIndex),
                        pointerIds.size,
                        Array(pointerIds.size) { index ->
                            MotionEvent.PointerProperties().apply {
                                id = pointerIds[index]
                                toolType = MotionEvent.TOOL_TYPE_FINGER
                            }
                        },
                        Array(pointerIds.size) { index ->
                            MotionEvent.PointerCoords().apply {
                                x = xs[index].toFloat()
                                y = ys[index].toFloat()
                                pressure = 1f
                                size = 1f
                            }
                        },
                        0,
                        0,
                        1f,
                        1f,
                        0,
                        0,
                        InputDevice.SOURCE_TOUCHSCREEN,
                        0,
                    )
                try {
                    injector.injectToTarget(displayId, event, targetUid)
                } finally {
                    event.recycle()
                }
            }
        }
    }

    override fun release() {
        close()
    }

    override fun close() {
        synchronized(lock) {
            if (isClosed) return
            isClosed = true
            identityCall(TAG, "Releasing the input session of display $displayId") {
                if (isWatchingApp) app.unlinkToDeath(appDeath, 0)
            }
        }
    }

    private fun watchApp() {
        synchronized(lock) {
            app.linkToDeath(appDeath, 0)
            isWatchingApp = true
        }
    }
}

internal fun motionAction(action: Int, actionIndex: Int): Int =
    when (action) {
        MotionEvent.ACTION_POINTER_DOWN,
        MotionEvent.ACTION_POINTER_UP ->
            action or (actionIndex shl MotionEvent.ACTION_POINTER_INDEX_SHIFT)
        else -> action
    }
