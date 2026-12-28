package io.github.octoclonius.libreauto.bluetooth

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.util.Log
import java.io.Closeable

class HandsFreeProfile(
    context: Context,
    private val adapter: BluetoothAdapter,
    private val onChanged: (isReady: Boolean) -> Unit,
) : Closeable {

    companion object {
        private const val TAG = "HandsFreeProfile"
    }

    private val lock = Any()
    private var proxy: BluetoothHeadset? = null
    private var isConnected = false
    private var isClosed = false

    val headset: BluetoothHeadset?
        get() = synchronized(lock) { proxy.takeIf { isConnected } }

    private val listener =
        object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                synchronized(lock) {
                    if (isClosed) {
                        adapter.closeProfileProxy(BluetoothProfile.HEADSET, proxy)
                        return
                    }
                    this@HandsFreeProfile.proxy = proxy as BluetoothHeadset
                    isConnected = true
                    onChanged(true)
                }
            }

            override fun onServiceDisconnected(profile: Int) {
                synchronized(lock) {
                    if (isClosed) return
                    isConnected = false
                    onChanged(false)
                }
            }
        }

    init {
        if (!adapter.getProfileProxy(context, listener, BluetoothProfile.HEADSET)) {
            Log.w(TAG, "Android refused the hands-free profile proxy")
        }
    }

    override fun close() {
        synchronized(lock) {
            isClosed = true
            proxy?.let { adapter.closeProfileProxy(BluetoothProfile.HEADSET, it) }
            proxy = null
        }
    }
}
