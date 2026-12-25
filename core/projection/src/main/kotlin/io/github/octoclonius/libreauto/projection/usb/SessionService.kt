package io.github.octoclonius.libreauto.projection.usb

import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.hardware.usb.UsbAccessory
import android.hardware.usb.UsbManager
import android.os.IBinder
import android.os.ParcelFileDescriptor
import android.util.Log
import io.github.octoclonius.libreauto.projection.CarTransport
import io.github.octoclonius.libreauto.projection.R
import io.github.octoclonius.libreauto.projection.closeAll
import io.github.octoclonius.libreauto.projection.projectionContainer
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class SessionService : Service() {

    companion object {
        private const val TAG = "SessionService"
        private const val CHANNEL_ID = "car_session"
        private const val NOTIFICATION_ID = 2

        fun start(context: Context, accessory: UsbAccessory) {
            context.startService(
                Intent(context, SessionService::class.java)
                    .putExtra(UsbManager.EXTRA_ACCESSORY, accessory)
            )
        }
    }

    private data class Attachment(val startId: Int, val accessory: UsbAccessory?)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val attachment = MutableStateFlow<Attachment?>(null)

    private val detachReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val accessory = intent.accessory() ?: return
                Log.i(TAG, "Car detached: ${accessory.model}")
                attachment.update { it?.copy(accessory = null) }
            }
        }

    override fun onCreate() {
        super.onCreate()
        scope.launch {
            attachment.filterNotNull().collectLatest { (startId, accessory) ->
                if (accessory != null) serve(accessory)
                stopSelf(startId)
            }
        }
        registerReceiver(
            detachReceiver,
            IntentFilter(UsbManager.ACTION_USB_ACCESSORY_DETACHED),
            RECEIVER_NOT_EXPORTED,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val accessory = intent?.accessory()
        if (accessory == null) {
            Log.w(TAG, "Started without an accessory")
            stopSelf(startId)
            return START_NOT_STICKY
        }
        try {
            startForeground(
                NOTIFICATION_ID,
                notification(),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE,
            )
        } catch (e: SecurityException) {
            Log.w(TAG, "Can't run in the foreground without access to ${accessory.model}", e)
            stopSelf(startId)
            return START_NOT_STICKY
        } catch (e: ForegroundServiceStartNotAllowedException) {
            Log.w(TAG, "Can't run in the foreground from the background", e)
            stopSelf(startId)
            return START_NOT_STICKY
        }
        Log.i(TAG, "Car attached: ${accessory.model}")
        attachment.value = Attachment(startId, accessory)
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        unregisterReceiver(detachReceiver)
        scope.cancel()
        super.onDestroy()
    }

    private suspend fun serve(accessory: UsbAccessory) {
        val transport = open(accessory) ?: return
        val isLost = projectionContainer.carConnection().run(transport)
        currentCoroutineContext().ensureActive()
        if (isLost) leaveAccessoryMode()
    }

    private fun leaveAccessoryMode() {
        projectionContainer.privilegedServiceConnection.call("leave accessory mode") {
            it.exitAccessoryMode()
        } ?: return
        Log.i(
            TAG,
            "Asked the privileged service to leave accessory mode so the car can connect again",
        )
    }

    private fun open(accessory: UsbAccessory): CarTransport? {
        val fd =
            try {
                getSystemService(UsbManager::class.java).openAccessory(accessory)
            } catch (e: RuntimeException) {
                Log.w(TAG, "Can't open ${accessory.model}", e)
                return null
            }
        if (fd == null) {
            Log.w(TAG, "Can't open ${accessory.model}")
            return null
        }
        return FileDescriptorTransport(fd)
    }

    private class FileDescriptorTransport(private val fd: ParcelFileDescriptor) : CarTransport {
        override val input: InputStream = FileInputStream(fd.fileDescriptor)
        override val output: OutputStream = FileOutputStream(fd.fileDescriptor)

        override fun close() {
            closeAll(TAG) { step("Closing the accessory") { fd.close() } }
        }
    }

    private fun notification(): Notification {
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.session_channel),
                    NotificationManager.IMPORTANCE_LOW,
                )
            )
        val launch =
            packageManager.getLaunchIntentForPackage(packageName)?.let {
                PendingIntent.getActivity(this, 0, it, PendingIntent.FLAG_IMMUTABLE)
            }
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.session_title))
            .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
            .setContentIntent(launch)
            .setOngoing(true)
            .build()
    }
}

internal fun Intent.accessory(): UsbAccessory? =
    getParcelableExtra(UsbManager.EXTRA_ACCESSORY, UsbAccessory::class.java)
