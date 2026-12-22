package io.github.octoclonius.libreauto.privileged

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.usb.UsbManager
import android.os.HandlerThread
import android.os.Parcel
import android.os.Process
import android.os.UserHandle
import android.util.Log
import android.view.Surface
import io.github.octoclonius.libreauto.car.api.CAR_SYSTEM_UI_SERVICE_INTERFACE
import io.github.octoclonius.libreauto.privileged.api.AudioInput
import io.github.octoclonius.libreauto.privileged.api.AudioOutput
import io.github.octoclonius.libreauto.privileged.api.DisplayTask
import io.github.octoclonius.libreauto.privileged.api.IAudioActivityListener
import io.github.octoclonius.libreauto.privileged.api.ICarAudioSession
import io.github.octoclonius.libreauto.privileged.api.ICarDisplaySession
import io.github.octoclonius.libreauto.privileged.api.IDisplayTaskListener
import io.github.octoclonius.libreauto.privileged.api.IOnMediaKeyEventSessionChangedListener
import io.github.octoclonius.libreauto.privileged.api.IPhoneBluetoothService
import io.github.octoclonius.libreauto.privileged.api.IPrivilegedService
import io.github.octoclonius.libreauto.privileged.audio.CarAudioSession
import io.github.octoclonius.libreauto.privileged.audio.audioRequestError
import io.github.octoclonius.libreauto.privileged.bluetooth.PhoneBluetoothService
import io.github.octoclonius.libreauto.privileged.calls.CallAccess
import io.github.octoclonius.libreauto.privileged.display.AmbientDisplay
import io.github.octoclonius.libreauto.privileged.display.CarDisplaySession
import io.github.octoclonius.libreauto.privileged.display.CompanionAssociation
import io.github.octoclonius.libreauto.privileged.display.DeclaredHome
import io.github.octoclonius.libreauto.privileged.display.displayRequestError
import io.github.octoclonius.libreauto.privileged.input.DisplayKeys
import io.github.octoclonius.libreauto.privileged.media.MediaKeyEventSessions
import io.github.octoclonius.libreauto.privileged.notifications.NotificationActions
import io.github.octoclonius.libreauto.privileged.notifications.notificationVisibilityRequestError
import io.github.octoclonius.libreauto.privileged.settings.PhoneSettings
import io.github.octoclonius.libreauto.privileged.settings.settingRequestError
import io.github.octoclonius.libreauto.privileged.tasks.restoreRequestError
import kotlin.system.exitProcess

class PrivilegedService(context: Context) : IPrivilegedService.Stub() {

    companion object {
        private const val TAG = "PrivilegedService"
    }

    private val appUid = context.applicationInfo.uid
    private val appPackage = context.packageName
    private val shellContext = ShellContext(context)
    private val association = CompanionAssociation(shellContext)
    private val ambientDisplay = AmbientDisplay(shellContext)
    private val keys = DisplayKeys(shellContext)
    private val settings = PhoneSettings(shellContext, appPackage)
    private val bluetoothService = PhoneBluetoothService(shellContext, settings, appUid)
    private val callAccess = CallAccess(shellContext)
    private val notificationActions =
        NotificationActions(UserHandle.getUserHandleForUid(appUid).userId)
    private val mediaKeyEventSessions = MediaKeyEventSessions(shellContext)
    private val displayLock = Any()
    private val audioLock = Any()
    private var carDisplay: CarDisplaySession? = null
    private var carAudio: CarAudioSession? = null
    private val audioThread = HandlerThread("car-audio").apply { start() }

    init {
        MainlineModules.initialize()
        identityCall(TAG, "Allowing the ambient display an earlier service suppressed") {
            ambientDisplay.allow()
        }
    }

    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        checkCaller(TAG, code) { isCallerAllowed(code, it, appUid, Process.myUid()) }
        return super.onTransact(code, data, reply, flags)
    }

    override fun destroy() {
        synchronized(displayLock) { releaseCarDisplay() }
        synchronized(audioLock) { releaseCarAudio() }
        exitProcess(0)
    }

    override fun getUid(): Int = Process.myUid()

    override fun createDisplay(
        surface: Surface,
        width: Int,
        height: Int,
        densityDpi: Int,
        home: ComponentName,
        systemUiPackage: String,
        openTasks: Array<DisplayTask>,
        frontTaskId: Int,
        tasks: IDisplayTaskListener,
    ): ICarDisplaySession {
        val error =
            displayRequestError(
                width,
                height,
                densityDpi,
                home.flattenToShortString(),
                declared(home),
            )
        if (error != null) throw IllegalArgumentException(error)
        val restoreError = restoreRequestError(openTasks.map { it.taskId }, frontTaskId)
        if (restoreError != null) Log.w(TAG, "Not bringing back the car's tasks: $restoreError")
        val restored = if (restoreError == null) openTasks.toList() else emptyList()
        synchronized(displayLock) {
            releaseCarDisplay()
            val created =
                CarDisplaySession.create(
                    shellContext,
                    association,
                    ambientDisplay,
                    keys,
                    appUid,
                    surface,
                    width,
                    height,
                    densityDpi,
                    home,
                    systemUiPackage,
                    restored,
                    frontTaskId,
                    tasks,
                )
            carDisplay = created
            return created
        }
    }

    override fun startAudio(
        outputs: Array<AudioOutput>,
        input: AudioInput?,
        listener: IAudioActivityListener,
    ): ICarAudioSession {
        val error = audioRequestError(outputs.toList(), input)
        if (error != null) throw IllegalArgumentException(error)
        synchronized(audioLock) {
            releaseCarAudio()
            val started =
                CarAudioSession(
                    shellContext,
                    outputs.toList(),
                    input,
                    listener,
                    audioThread.looper,
                    appUid,
                )
            started.start()
            carAudio = started
            return started
        }
    }

    override fun setPhoneSetting(requester: String, setting: Int, isOn: Boolean) {
        checkedCall(TAG, "Changing the setting $setting", settingRequestError(setting)) {
            settings.set(requester, setting, isOn)
        }
    }

    override fun allowCallAccess(packageName: String): Boolean {
        val uid = callAccessUid(packageName)
        return reportingCall(TAG, "Allowing $packageName the phone's calls") {
            callAccess.allow(uid, packageName)
        }
    }

    override fun resetCallAccess(packageName: String) {
        if (!isInstalled(packageName)) {
            Log.i(TAG, "$packageName isn't installed: its access to the phone's calls is gone")
            return
        }
        val uid = callAccessUid(packageName)
        reportingCall(TAG, "Resetting $packageName's access to the phone's calls") {
            callAccess.reset(uid, packageName)
        }
    }

    override fun onNotificationClick(requester: String, key: String, rank: Int, count: Int) {
        checkedCall(
            TAG,
            "Reporting a notification click",
            notificationVisibilityRequestError(rank, count),
        ) {
            notificationActions.click(requester, key, rank, count)
        }
    }

    override fun onNotificationClear(
        requester: String,
        pkg: String,
        user: UserHandle,
        key: String,
        isHeadsUp: Boolean,
        rank: Int,
        count: Int,
    ) {
        checkedCall(
            TAG,
            "Reporting a notification dismissal",
            notificationVisibilityRequestError(rank, count),
        ) {
            notificationActions.clear(requester, pkg, user.userId, key, isHeadsUp, rank, count)
        }
    }

    override fun onNotificationDirectReplied(requester: String, key: String) {
        identityCall(TAG, "Reporting a notification direct reply") {
            notificationActions.directReplied(requester, key)
        }
    }

    override fun getBluetoothService(): IPhoneBluetoothService = bluetoothService

    override fun addOnMediaKeyEventSessionChangedListener(
        listener: IOnMediaKeyEventSessionChangedListener
    ) {
        reportingCall(TAG, "Watching the media key event session") {
            mediaKeyEventSessions.add(listener)
        }
    }

    override fun removeOnMediaKeyEventSessionChangedListener(
        listener: IOnMediaKeyEventSessionChangedListener
    ) {
        identityCall(TAG, "Stopping watching the media key event session") {
            mediaKeyEventSessions.remove(listener)
        }
    }

    override fun getMediaKeyEventSessionPackageName(): String =
        reportingCall(TAG, "Reading the media key event session's package") {
            mediaKeyEventSessions.packageName
        }

    override fun exitAccessoryMode() {
        identityCall(TAG, "Leaving USB accessory mode") {
            val none = UsbManager::class.java.getField("FUNCTION_NONE").getLong(null)
            UsbManager::class
                .java
                .getMethod("setCurrentFunctions", Long::class.javaPrimitiveType)
                .invoke(shellContext.getSystemService(UsbManager::class.java), none)
            Log.i(TAG, "Left USB accessory mode")
        }
    }

    private fun callAccessUid(packageName: String): Int {
        if (packageName == appPackage) return appUid
        val systemUi = declaredSystemUi(packageName)
        val error = systemUiRequestError(packageName, systemUi)
        if (error != null) throw IllegalArgumentException(error)
        return requireNotNull(systemUi).uid
    }

    private fun declaredSystemUi(packageName: String): DeclaredSystemUi? =
        reportingCall(TAG, "Looking up $packageName's car system UI") {
            shellContext.packageManager
                .queryIntentServices(
                    Intent(CAR_SYSTEM_UI_SERVICE_INTERFACE).setPackage(packageName),
                    0,
                )
                .firstOrNull()
                ?.serviceInfo
                ?.let { DeclaredSystemUi(it.exported, it.permission, it.applicationInfo.uid) }
        }

    private fun isInstalled(packageName: String): Boolean =
        try {
            shellContext.packageManager.getPackageUid(packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }

    private fun declared(home: ComponentName): DeclaredHome? =
        try {
            shellContext.packageManager.getActivityInfo(home, 0).let {
                DeclaredHome(it.exported, it.permission)
            }
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }

    private fun releaseCarDisplay() {
        carDisplay?.close()
        carDisplay = null
    }

    private fun releaseCarAudio() {
        carAudio?.close()
        carAudio = null
    }
}
