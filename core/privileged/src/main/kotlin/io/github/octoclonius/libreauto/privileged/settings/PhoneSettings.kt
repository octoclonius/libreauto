package io.github.octoclonius.libreauto.privileged.settings

import android.Manifest
import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.wifi.WifiManager
import android.os.Process
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import android.util.Log
import io.github.octoclonius.libreauto.car.api.PhoneSetting

internal class PhoneSettings(private val context: Context, private val appPackage: String) {

    companion object {
        private const val TAG = "PhoneSettings"
    }

    fun set(requester: String, setting: Int, isOn: Boolean) {
        val isDone =
            when (setting) {
                PhoneSetting.WIFI -> setWifi(isOn)
                PhoneSetting.BLUETOOTH -> setBluetooth(requester, isOn)
                PhoneSetting.MOBILE_DATA -> setMobileData(isOn)
                PhoneSetting.AIRPLANE_MODE -> setAirplaneMode(isOn)
                PhoneSetting.DO_NOT_DISTURB -> setDoNotDisturb(requester, isOn)
                PhoneSetting.LOCATION -> setLocation(isOn)
                else -> false
            }
        if (isDone) {
            Log.i(
                TAG,
                "Asked Android to turn the setting $setting ${if (isOn) "on" else "off"} for $requester",
            )
        } else {
            Log.w(
                TAG,
                "Couldn't turn the setting $setting ${if (isOn) "on" else "off"} for $requester",
            )
        }
    }

    fun turnOnBluetooth(): Boolean = setBluetooth(appPackage, true)

    @Suppress("DEPRECATION")
    private fun setWifi(isOn: Boolean): Boolean =
        context.getSystemService(WifiManager::class.java).setWifiEnabled(isOn)

    @Suppress("DEPRECATION")
    private fun setBluetooth(requester: String, isOn: Boolean): Boolean {
        if (!isAllowedNearbyDevices(requester)) {
            Log.w(
                TAG,
                "$requester may not connect to nearby devices, so it may not turn Bluetooth on or off",
            )
            return false
        }
        val adapter = context.getSystemService(BluetoothManager::class.java).adapter
        return if (isOn) adapter.enable() else adapter.disable()
    }

    private fun isAllowedNearbyDevices(packageName: String): Boolean =
        context.packageManager.checkPermission(
            Manifest.permission.BLUETOOTH_CONNECT,
            packageName,
        ) == PackageManager.PERMISSION_GRANTED

    private fun setMobileData(isOn: Boolean): Boolean {
        val subscription = SubscriptionManager.getDefaultDataSubscriptionId()
        if (!SubscriptionManager.isValidSubscriptionId(subscription)) return false
        context
            .getSystemService(TelephonyManager::class.java)
            .createForSubscriptionId(subscription)
            .setDataEnabledForReason(TelephonyManager.DATA_ENABLED_REASON_USER, isOn)
        return true
    }

    private fun setAirplaneMode(isOn: Boolean): Boolean {
        context.getSystemService(ConnectivityManager::class.java).setAirplaneMode(isOn)
        return true
    }

    private fun setDoNotDisturb(requester: String, isOn: Boolean): Boolean {
        val notifications = context.getSystemService(NotificationManager::class.java)
        if (!notifications.isNotificationPolicyAccessGrantedForPackage(requester)) {
            Log.w(
                TAG,
                "$requester has no Do Not Disturb access, so it may not turn Do Not Disturb on or off",
            )
            return false
        }
        notifications.setInterruptionFilter(
            if (isOn) {
                NotificationManager.INTERRUPTION_FILTER_PRIORITY
            } else {
                NotificationManager.INTERRUPTION_FILTER_ALL
            }
        )
        return true
    }

    private fun setLocation(isOn: Boolean): Boolean {
        context
            .getSystemService(LocationManager::class.java)
            .setLocationEnabledForUser(isOn, Process.myUserHandle())
        return true
    }
}
