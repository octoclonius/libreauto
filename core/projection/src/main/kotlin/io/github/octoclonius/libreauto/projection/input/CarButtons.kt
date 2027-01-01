package io.github.octoclonius.libreauto.projection.input

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Process
import android.os.UserHandle
import android.telecom.TelecomManager
import android.util.Log
import io.github.octoclonius.libreauto.car.api.CarTask
import io.github.octoclonius.libreauto.projection.calls.PhoneCalls
import io.github.octoclonius.libreauto.projection.display.CarDisplay
import io.github.octoclonius.libreauto.projection.media.pressMediaKey
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.roles.CarSystemUiConnection
import io.github.octoclonius.libreauto.projection.tasks.CarTasks
import io.github.octoclonius.libreauto.projection.video.VideoChannel
import io.github.octoclonius.libreauto.protocol.input.KeyCode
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

        private val MEDIA_BUTTONS =
            setOf(
                KeyCode.MEDIA_PLAY_PAUSE,
                KeyCode.MEDIA_STOP,
                KeyCode.MEDIA_NEXT,
                KeyCode.MEDIA_PREVIOUS,
                KeyCode.MEDIA_REWIND,
                KeyCode.MEDIA_FAST_FORWARD,
                KeyCode.MEDIA_PLAY,
                KeyCode.MEDIA_PAUSE,
            )
    }

    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val telecomManager = context.getSystemService(TelecomManager::class.java)
    private val packageManager = context.packageManager
    private val ownUser = Process.myUserHandle()
    private var showJob: Job? = null

    fun onRelease(code: Int) {
        when (code) {
            in MEDIA_BUTTONS -> audioManager.pressMediaKey(code)
            KeyCode.MEDIA,
            KeyCode.MUSIC -> showMediaApp()
            KeyCode.NAVIGATION -> showMapsApp()
            KeyCode.TEL -> showPhone()
            KeyCode.HOME ->
                show {
                    systemUi.closeSystemDialogs()
                    carDisplay.showHome()
                }
            KeyCode.BACK ->
                if (video.isProjected) {
                    systemUi.onBack()
                } else {
                    Log.i(TAG, "Dropped the car's BACK: the car shows its own screen")
                }
            KeyCode.CALL -> calls.acceptRingingCall()
            KeyCode.ENDCALL -> calls.endCall()
        }
    }

    private fun showMediaApp() {
        val app = privileged.call("read which app receives media keys") { it.mediaKeyEventApp }
        if (app == null) {
            Log.i(
                TAG,
                "The car's media button shows nothing: no app is known to receive media keys",
            )
            return
        }
        val user = app.user ?: ownUser
        val launch = packageManager.getLaunchIntentForPackage(app.packageName)
        showApp("media", app.packageName, launch.takeIf { user == ownUser }, user)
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

    private fun showApp(
        button: String,
        packageName: String,
        launch: Intent?,
        user: UserHandle = ownUser,
    ) {
        if (launch == null && taskOf(packageName, user) == null) {
            Log.w(
                TAG,
                "The car's $button button can't open $packageName of $user: " +
                    "LibreAuto finds no launcher activity it can start",
            )
            return
        }
        show {
            systemUi.closeSystemDialogs()
            val task = taskOf(packageName, user)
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

    private fun taskOf(packageName: String, user: UserHandle): CarTask? =
        tasks.state.value.tasks.firstOrNull {
            it.packageName == packageName && UserHandle.getUserHandleForUid(it.uid) == user
        }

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
