package io.github.octoclonius.libreauto.privileged

import android.app.IActivityTaskManager
import android.app.INotificationManager
import android.bluetooth.IBluetoothManager
import android.companion.CompanionDeviceManager
import android.companion.ICompanionDeviceManager
import android.companion.virtual.IVirtualDeviceManager
import android.companion.virtual.VirtualDeviceManager
import android.content.Context
import android.net.wifi.IWifiManager
import android.os.IBinder
import android.os.ServiceManager
import android.telephony.TelephonyManager
import android.view.IWindowManager
import com.android.internal.statusbar.IStatusBarService
import com.android.internal.telephony.ISub
import com.android.internal.telephony.ITelephony

internal object SystemServices {

    private const val BLUETOOTH_MANAGER_SERVICE = "bluetooth_manager"
    private const val SUBSCRIPTION_SERVICE = "isub"

    fun companionDeviceManager(context: Context): CompanionDeviceManager =
        construct(
            CompanionDeviceManager::class.java,
            ICompanionDeviceManager::class.java,
            ICompanionDeviceManager.Stub.asInterface(service(Context.COMPANION_DEVICE_SERVICE)),
            context,
        )

    fun virtualDeviceManager(context: Context): VirtualDeviceManager =
        construct(
            VirtualDeviceManager::class.java,
            IVirtualDeviceManager::class.java,
            IVirtualDeviceManager.Stub.asInterface(service(Context.VIRTUAL_DEVICE_SERVICE)),
            context,
        )

    fun telephonyManager(context: Context): TelephonyManager =
        TelephonyManager::class.java.getConstructor(Context::class.java).newInstance(context)

    fun windowManager(): IWindowManager =
        IWindowManager.Stub.asInterface(service(Context.WINDOW_SERVICE))

    fun activityTaskManager(): IActivityTaskManager =
        IActivityTaskManager.Stub.asInterface(
            service(Context::class.java.getField("ACTIVITY_TASK_SERVICE").get(null) as String)
        )

    fun statusBarService(): IStatusBarService =
        IStatusBarService.Stub.asInterface(
            service(Context::class.java.getField("STATUS_BAR_SERVICE").get(null) as String)
        )

    fun bluetoothManager(): IBluetoothManager =
        IBluetoothManager.Stub.asInterface(service(BLUETOOTH_MANAGER_SERVICE))

    fun subscriptionService(): ISub = ISub.Stub.asInterface(service(SUBSCRIPTION_SERVICE))

    fun telephony(): ITelephony = ITelephony.Stub.asInterface(service(Context.TELEPHONY_SERVICE))

    fun notificationManager(): INotificationManager =
        INotificationManager.Stub.asInterface(service(Context.NOTIFICATION_SERVICE))

    fun wifiManager(): IWifiManager = IWifiManager.Stub.asInterface(service(Context.WIFI_SERVICE))

    private fun <T> construct(
        type: Class<T>,
        serviceType: Class<*>,
        service: Any,
        context: Context,
    ): T =
        type
            .getDeclaredConstructor(serviceType, Context::class.java)
            .apply { isAccessible = true }
            .newInstance(service, context)

    private fun service(name: String): IBinder =
        ServiceManager.getService(name) ?: error("No $name service")
}
