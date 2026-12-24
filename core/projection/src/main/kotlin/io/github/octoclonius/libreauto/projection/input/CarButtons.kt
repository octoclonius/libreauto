package io.github.octoclonius.libreauto.projection.input

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.telecom.TelecomManager
import android.util.Log
import android.view.KeyEvent
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.car.api.ICarSystemUiService
import io.github.octoclonius.libreauto.projection.calls.PhoneCalls
import io.github.octoclonius.libreauto.projection.display.CarDisplay
import io.github.octoclonius.libreauto.projection.media.pressMediaKey
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.roles.CarSystemUiConnection
import io.github.octoclonius.libreauto.projection.tasks.CarTasks
import io.github.octoclonius.libreauto.projection.video.VideoChannel
import io.github.octoclonius.libreauto.protocol.input.CarButton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal class CarButtons(
    private val context: Context,
    private val calls: PhoneCalls,
    private val carDisplay: CarDisplay,
    private val tasks: CarTasks,
    private val systemUi: CarSystemUiConnection,
    private val privileged: PrivilegedServiceConnection,
    private val scope: CoroutineScope,
    private val video: VideoChannel,
) {

    companion object {
        private const val TAG = "CarButtons"

        private val MEDIA_KEYS =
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
    private val telecomManager = context.getSystemService(TelecomManager::class.java)
    private val packageManager = context.packageManager
    private var showJob: Job? = null

    fun onRelease(code: Int) {
        when (code) {
            in MEDIA_KEYS -> audioManager.pressMediaKey(MEDIA_KEYS.getValue(code))
            CarButton.MEDIA,
            CarButton.MUSIC -> showMediaApp()
            CarButton.NAVIGATION -> showMapsApp()
            CarButton.TEL -> showPhone()
            CarButton.HOME ->
                show {
                    systemUi.closeSystemDialogs(ICarSystemUiService.SYSTEM_DIALOG_REASON_HOME_KEY)
                    carDisplay.showHome()
                }
            CarButton.BACK ->
                if (video.isProjected) {
                    systemUi.onKey(KeyEvent.KEYCODE_BACK)
                } else {
                    Log.i(TAG, "Dropped the car's BACK: the car shows its own screen")
                }
            CarButton.CALL -> {
                Log.i(TAG, "The car's call button answers the ringing call, if any")
                calls.acceptRingingCall()
            }
            CarButton.END_CALL -> {
                Log.i(TAG, "The car's end call button rejects or ends a call, if any")
                calls.endCall()
            }
        }
    }

    private fun showMediaApp() {
        val packageName =
            privileged.call("read which app receives media keys") {
                it.mediaKeyEventSessionPackageName
            }
        if (packageName.isNullOrEmpty()) {
            Log.i(
                TAG,
                "The car's media button shows nothing: no app is known to receive media keys",
            )
            return
        }
        showApp("media", packageName, packageManager.getLaunchIntentForPackage(packageName))
    }

    private fun showMapsApp() {
        val maps =
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MAPS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val resolved = packageManager.resolveActivity(maps, PackageManager.MATCH_DEFAULT_ONLY)
        if (resolved == null) {
            Log.i(TAG, "The car's navigation button shows nothing: the phone has no maps app")
            return
        }
        showApp("navigation", resolved.activityInfo.packageName, maps)
    }

    private fun showPhone() {
        if (calls.isInCall.value) {
            Log.i(TAG, "The car's phone button asks for the in-call screen")
            show { systemUi.showInCallScreen() }
            return
        }
        val packageName = telecomManager.defaultDialerPackage
        if (packageName == null) {
            Log.i(TAG, "The car's phone button shows nothing: the phone has no default phone app")
            return
        }
        showApp("phone", packageName, packageManager.getLaunchIntentForPackage(packageName))
    }

    private fun showApp(button: String, packageName: String, launch: Intent?) {
        if (launch == null && taskOf(packageName) == null) {
            Log.w(
                TAG,
                "The car's $button button can't open $packageName: LibreAuto finds no launcher activity in it",
            )
            return
        }
        show {
            systemUi.closeSystemDialogs(reason = null)
            val task = taskOf(packageName)
            if (task != null) {
                Log.i(TAG, "The car's $button button shows $packageName's task ${task.taskId}")
                tasks.show(task)
            } else if (launch != null) {
                Log.i(TAG, "The car's $button button opens $packageName")
                launch.addFlags(
                    Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED or Intent.FLAG_ACTIVITY_TASK_ON_HOME
                )
                carDisplay.showActivity(
                    PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_IMMUTABLE)
                )
            }
        }
    }

    private fun taskOf(packageName: String): CarTask? =
        tasks.state.value.tasks.firstOrNull { it.packageName == packageName }

    private fun show(action: () -> Unit) {
        val isStarting = carDisplay.session.value == null
        showJob?.cancel()
        showJob = scope.launch {
            if (!video.requestFocus()) {
                Log.i(TAG, "Dropped the car's button: the car kept its own screen")
                return@launch
            }
            if (isStarting) tasks.state.first { it.isHomeStarted }
            action()
        }
    }
}
