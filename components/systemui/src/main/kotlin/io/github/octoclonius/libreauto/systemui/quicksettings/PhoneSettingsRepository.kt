package io.github.octoclonius.libreauto.systemui.quicksettings

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.WifiManager
import android.provider.Settings
import android.telephony.SubscriptionManager
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import io.github.octoclonius.libreauto.triggers.broadcastTriggers
import io.github.octoclonius.libreauto.triggers.globalSettingTriggers
import io.github.octoclonius.libreauto.triggers.isGranted
import io.github.octoclonius.libreauto.triggers.permissionTriggers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge

internal data class PhoneSettingsState(
    val isWifiOn: Boolean,
    val isBluetoothOn: Boolean,
    val isBluetoothToggleAllowed: Boolean,
    val isMobileDataOn: Boolean?,
    val isAirplaneModeOn: Boolean,
    val isDoNotDisturbOn: Boolean,
    val isDoNotDisturbToggleAllowed: Boolean,
    val isLocationOn: Boolean,
)

@OptIn(ExperimentalCoroutinesApi::class)
internal class PhoneSettingsRepository(private val context: Context) {

    companion object {
        private const val BLUETOOTH_ON = 1
        private const val ACTION_DEFAULT_DATA_SUBSCRIPTION_CHANGED =
            "android.intent.action.ACTION_DEFAULT_DATA_SUBSCRIPTION_CHANGED"
    }

    private val wifi = context.getSystemService(WifiManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private val location = context.getSystemService(LocationManager::class.java)

    val settings: Flow<PhoneSettingsState> =
        broadcastTriggers(context, ACTION_DEFAULT_DATA_SUBSCRIPTION_CHANGED)
            .map { SubscriptionManager.getDefaultDataSubscriptionId() }
            .distinctUntilChanged()
            .map(::mobileDataTelephony)
            .flatMapLatest { telephony -> triggers(telephony).map { state(telephony) } }
            .distinctUntilChanged()

    private fun mobileDataTelephony(subscription: Int): TelephonyManager? {
        val hasMobileData =
            context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY_DATA) &&
                SubscriptionManager.isValidSubscriptionId(subscription)
        if (!hasMobileData) return null
        return context
            .getSystemService(TelephonyManager::class.java)
            .createForSubscriptionId(subscription)
    }

    private fun triggers(telephony: TelephonyManager?): Flow<Unit> =
        merge(
            broadcastTriggers(
                context,
                WifiManager.WIFI_STATE_CHANGED_ACTION,
                Intent.ACTION_AIRPLANE_MODE_CHANGED,
                NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED,
                NotificationManager.ACTION_NOTIFICATION_POLICY_ACCESS_GRANTED_CHANGED,
                LocationManager.MODE_CHANGED_ACTION,
            ),
            globalSettingTriggers(context.contentResolver, Settings.Global.BLUETOOTH_ON),
            permissionTriggers(context, Manifest.permission.BLUETOOTH_CONNECT),
            if (telephony == null) emptyFlow() else mobileDataTriggers(telephony),
        )

    private fun mobileDataTriggers(telephony: TelephonyManager): Flow<Unit> = callbackFlow {
        val callback =
            object : TelephonyCallback(), TelephonyCallback.UserMobileDataStateListener {
                override fun onUserMobileDataStateChanged(enabled: Boolean) {
                    trySend(Unit)
                }
            }
        telephony.registerTelephonyCallback(context.mainExecutor, callback)
        trySend(Unit)
        awaitClose { telephony.unregisterTelephonyCallback(callback) }
    }

    @SuppressLint("MissingPermission")
    private fun state(telephony: TelephonyManager?): PhoneSettingsState =
        PhoneSettingsState(
            isWifiOn =
                wifi.wifiState == WifiManager.WIFI_STATE_ENABLED ||
                    wifi.wifiState == WifiManager.WIFI_STATE_ENABLING,
            isBluetoothOn =
                Settings.Global.getInt(context.contentResolver, Settings.Global.BLUETOOTH_ON, 0) ==
                    BLUETOOTH_ON,
            isBluetoothToggleAllowed = context.isGranted(Manifest.permission.BLUETOOTH_CONNECT),
            isMobileDataOn = telephony?.isDataEnabled,
            isAirplaneModeOn = isAirplaneModeOn(context),
            isDoNotDisturbOn =
                notifications.currentInterruptionFilter !=
                    NotificationManager.INTERRUPTION_FILTER_ALL &&
                    notifications.currentInterruptionFilter !=
                        NotificationManager.INTERRUPTION_FILTER_UNKNOWN,
            isDoNotDisturbToggleAllowed = notifications.isNotificationPolicyAccessGranted,
            isLocationOn = location.isLocationEnabled,
        )
}

internal fun isAirplaneModeOn(context: Context): Boolean =
    Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
