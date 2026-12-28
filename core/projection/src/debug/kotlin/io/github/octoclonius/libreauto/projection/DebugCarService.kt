package io.github.octoclonius.libreauto.projection

import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.LocalServerSocket
import android.net.LocalSocket
import android.os.IBinder
import android.os.Process
import android.util.Log
import io.github.octoclonius.libreauto.teardown.closeAll
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlin.concurrent.thread
import kotlinx.coroutines.runBlocking

class DebugCarService : Service() {

    companion object {
        private const val TAG = "DebugCarService"
        private const val SOCKET_NAME = "libreauto"
        private const val CHANNEL_ID = "debug_car"
        private const val NOTIFICATION_ID = 1

        fun start(context: Context) {
            try {
                context.startForegroundService(Intent(context, DebugCarService::class.java))
            } catch (e: ForegroundServiceStartNotAllowedException) {
                Log.w(TAG, "Can't start in the background; open LibreAuto to start it", e)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        startForeground(
            NOTIFICATION_ID,
            notification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE,
        )
        val server =
            try {
                LocalServerSocket(SOCKET_NAME)
            } catch (e: IOException) {
                Log.e(TAG, "Can't listen on @$SOCKET_NAME", e)
                stopSelf()
                return
            }
        thread(isDaemon = true, name = "debug-car") { acceptAll(server) }
        Log.i(TAG, "Listening on @$SOCKET_NAME")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_NOT_STICKY

    override fun onBind(intent: Intent?): IBinder? = null

    private fun acceptAll(server: LocalServerSocket) {
        while (true) {
            val client =
                try {
                    server.accept()
                } catch (e: IOException) {
                    Log.e(TAG, "Accept on @$SOCKET_NAME failed", e)
                    return
                }
            try {
                client.use(::accept)
            } catch (e: IOException) {
                Log.w(TAG, "Connection on @$SOCKET_NAME failed", e)
            }
        }
    }

    private fun accept(client: LocalSocket) {
        val peer = client.peerCredentials
        if (peer.uid != Process.SHELL_UID) {
            Log.w(TAG, "Refused uid ${peer.uid} (pid ${peer.pid}) on @$SOCKET_NAME")
            return
        }
        Log.i(TAG, "Car connected on @$SOCKET_NAME (pid ${peer.pid})")
        runBlocking { projectionContainer.carConnection.run(SocketTransport(client)) }
    }

    private class SocketTransport(private val socket: LocalSocket) : CarTransport {
        override val input: InputStream = socket.inputStream
        override val output: OutputStream = socket.outputStream

        override fun close() {
            closeAll(TAG) {
                step("Shutting down the input from the car") { socket.shutdownInput() }
                step("Shutting down the output to the car") { socket.shutdownOutput() }
            }
        }
    }

    private fun notification(): Notification {
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.debug_car_channel),
                    NotificationManager.IMPORTANCE_MIN,
                )
            )
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.debug_car_title))
            .setContentText(getString(R.string.debug_car_text))
            .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
            .setOngoing(true)
            .build()
    }
}
