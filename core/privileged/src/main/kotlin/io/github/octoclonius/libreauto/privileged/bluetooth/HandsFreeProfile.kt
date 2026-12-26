package io.github.octoclonius.libreauto.privileged.bluetooth

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.util.Log
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

internal class HandsFreeProfile(
    private val context: Context,
    private val adapter: BluetoothAdapter,
) {

    companion object {
        private const val TAG = "HandsFreeProfile"
        private const val PROFILE_TIMEOUT_MILLIS = 4_000L
    }

    private val lock = Any()
    private var headset: BluetoothHeadset? = null

    fun headset(): BluetoothHeadset? {
        synchronized(lock) {
            headset?.let {
                return it
            }
        }
        val connected = CountDownLatch(1)
        val listener =
            object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                    synchronized(lock) { headset = proxy as BluetoothHeadset }
                    connected.countDown()
                }

                override fun onServiceDisconnected(profile: Int) {
                    synchronized(lock) { headset = null }
                }
            }
        if (!adapter.getProfileProxy(context, listener, BluetoothProfile.HEADSET)) {
            Log.w(TAG, "Android refused the hands-free profile proxy")
            return null
        }
        if (!connected.await(PROFILE_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)) {
            Log.w(TAG, "No hands-free profile proxy after $PROFILE_TIMEOUT_MILLIS ms")
        }
        return synchronized(lock) { headset }
    }
}
