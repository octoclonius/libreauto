package io.github.octoclonius.libreauto.projection.input

import android.app.PendingIntent
import android.content.Context
import android.media.AudioManager
import android.util.Log
import android.view.KeyEvent
import io.github.octoclonius.libreauto.car.api.ICarSystemUiService
import io.github.octoclonius.libreauto.projection.calls.PhoneCalls
import io.github.octoclonius.libreauto.projection.display.CarDisplay
import io.github.octoclonius.libreauto.projection.media.pressMediaKey
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.systemui.CarSystemUiConnection
import io.github.octoclonius.libreauto.projection.tasks.CarTasks
import io.github.octoclonius.libreauto.protocol.input.CarButton

internal class CarButtons(
    private val context: Context,
    private val calls: PhoneCalls,
    private val carDisplay: CarDisplay,
    private val tasks: CarTasks,
    private val systemUi: CarSystemUiConnection,
    private val privileged: PrivilegedServiceConnection,
) {

    private companion object {
        const val TAG = "CarButtons"

        val MEDIA_KEYS =
            mapOf(
                CarButton.PLAY_PAUSE to KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                CarButton.STOP to KeyEvent.KEYCODE_MEDIA_STOP,
                CarButton.NEXT to KeyEvent.KEYCODE_MEDIA_NEXT,
                CarButton.PREVIOUS to KeyEvent.KEYCODE_MEDIA_PREVIOUS,
                CarButton.REWIND to KeyEvent.KEYCODE_MEDIA_REWIND,
                CarButton.FAST_FORWARD to KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
                CarButton.PLAY to KeyEvent.KEYCODE_MEDIA_PLAY,
                CarButton.PAUSE to KeyEvent.KEYCODE_MEDIA_PAUSE,
            )
    }

    private val audioManager = context.getSystemService(AudioManager::class.java)

    fun onRelease(code: Int) {
        val mediaKey = MEDIA_KEYS[code]
        if (mediaKey != null) {
            audioManager.pressMediaKey(mediaKey)
        } else if (code == CarButton.MEDIA || code == CarButton.MUSIC) {
            showMediaApp()
        } else if (code == CarButton.HOME) {
            systemUi.closeSystemDialogs(ICarSystemUiService.SYSTEM_DIALOG_REASON_HOME_KEY)
            carDisplay.showHome()
        } else if (code == CarButton.BACK) {
            systemUi.onKey(KeyEvent.KEYCODE_BACK)
        } else if (code == CarButton.CALL) {
            Log.i(TAG, "The car's call button answers the ringing call, if any")
            calls.acceptRingingCall()
        } else if (code == CarButton.END_CALL) {
            Log.i(TAG, "The car's end call button rejects or ends a call, if any")
            calls.endCall()
        }
    }

    private fun showMediaApp() {
        val packageName =
            privileged.call("read which app receives media keys") {
                it.mediaKeyEventSessionPackageName
            }
        if (packageName.isNullOrEmpty()) {
            Log.i(TAG, "The car's media button shows nothing: no app receives media keys")
            return
        }
        val task = tasks.state.value.tasks.firstOrNull { it.packageName == packageName }
        if (task != null) {
            Log.i(TAG, "The car's media button shows $packageName's task ${task.taskId}")
            tasks.show(task)
            return
        }
        val launch = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launch == null) {
            Log.w(
                TAG,
                "The car's media button can't open $packageName: it has no launcher activity",
            )
            return
        }
        Log.i(TAG, "The car's media button opens $packageName")
        carDisplay.showActivity(
            PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_IMMUTABLE)
        )
    }
}
