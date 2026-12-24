package io.github.octoclonius.libreauto.systemui.rail

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.PowerManager
import io.github.octoclonius.libreauto.systemui.broadcastTriggers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull

private const val PERCENT = 100

private const val CHARGING_POLICY_ADAPTIVE_LONGLIFE = 4

internal data class BatteryState(
    val percent: Int,
    val isPluggedIn: Boolean,
    val isChargingPaused: Boolean,
    val isPowerSaveMode: Boolean,
)

internal fun phoneBattery(context: Context): Flow<BatteryState> =
    broadcastTriggers(
            context,
            Intent.ACTION_BATTERY_CHANGED,
            PowerManager.ACTION_POWER_SAVE_MODE_CHANGED,
        )
        .mapNotNull { batteryState(context) }

private fun batteryState(context: Context): BatteryState? {
    val battery =
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return null
    val level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
    val scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, PERCENT)
    val isPluggedIn = battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
    val isCharging =
        battery.getIntExtra(BatteryManager.EXTRA_STATUS, 0) ==
            BatteryManager.BATTERY_STATUS_CHARGING
    return BatteryState(
        percent = level * PERCENT / scale.coerceAtLeast(1),
        isPluggedIn = isPluggedIn,
        isChargingPaused =
            isPluggedIn &&
                !isCharging &&
                battery.getIntExtra(BatteryManager.EXTRA_CHARGING_STATUS, 0) ==
                    CHARGING_POLICY_ADAPTIVE_LONGLIFE,
        isPowerSaveMode = context.getSystemService(PowerManager::class.java).isPowerSaveMode,
    )
}
