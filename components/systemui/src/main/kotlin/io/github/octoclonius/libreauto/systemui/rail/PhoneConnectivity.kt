package io.github.octoclonius.libreauto.systemui.rail

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import android.telephony.CellSignalStrength
import android.telephony.ServiceState
import android.telephony.SignalStrength
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import io.github.octoclonius.libreauto.systemui.quicksettings.isAirplaneModeOn
import io.github.octoclonius.libreauto.triggers.broadcastTriggers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart

internal data class Connectivity(val wifiLevel: Int?, val cellular: Cellular?)

internal sealed interface Cellular {
    data object AirplaneMode : Cellular

    data object NoService : Cellular

    data class Signal(val level: Int) : Cellular
}

internal fun phoneConnectivity(context: Context): Flow<Connectivity> =
    combine(wifiLevel(context), cellular(context), ::Connectivity)

private fun wifiLevel(context: Context): Flow<Int?> = callbackFlow {
    val wifi = context.getSystemService(WifiManager::class.java)
    val connectivity = context.getSystemService(ConnectivityManager::class.java)
    val levels = HashMap<Network, Int>()
    val callback =
        object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(
                network: Network,
                capabilities: NetworkCapabilities,
            ) {
                val rssi = (capabilities.transportInfo as? WifiInfo)?.rssi
                levels[network] =
                    if (rssi == null) CellSignalStrength.SIGNAL_STRENGTH_NONE_OR_UNKNOWN
                    else
                        wifi.calculateSignalLevel(rssi) * CellSignalStrength.SIGNAL_STRENGTH_GREAT /
                            wifi.maxSignalLevel
                trySend(levels.values.maxOrNull())
            }

            override fun onLost(network: Network) {
                levels.remove(network)
                trySend(levels.values.maxOrNull())
            }
        }
    trySend(null)
    connectivity.registerNetworkCallback(
        NetworkRequest.Builder()
            .clearCapabilities()
            .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
            .build(),
        callback,
        Handler(Looper.getMainLooper()),
    )
    awaitClose { connectivity.unregisterNetworkCallback(callback) }
}

private fun cellular(context: Context): Flow<Cellular?> {
    val hasCellular =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_TELEPHONY_RADIO_ACCESS)
    if (!hasCellular) return flowOf(null)
    return combine(
        broadcastTriggers(context, Intent.ACTION_AIRPLANE_MODE_CHANGED),
        cellularSignal(context).onStart { emit(null) },
    ) { _, signal ->
        if (isAirplaneModeOn(context)) Cellular.AirplaneMode else signal
    }
}

private fun cellularSignal(context: Context): Flow<Cellular?> = callbackFlow {
    val telephony = context.getSystemService(TelephonyManager::class.java)
    var isInService = false
    var level = CellSignalStrength.SIGNAL_STRENGTH_NONE_OR_UNKNOWN
    val callback =
        object :
            TelephonyCallback(),
            TelephonyCallback.ServiceStateListener,
            TelephonyCallback.SignalStrengthsListener {
            override fun onServiceStateChanged(serviceState: ServiceState) {
                isInService = serviceState.state == ServiceState.STATE_IN_SERVICE
                send()
            }

            override fun onSignalStrengthsChanged(signalStrength: SignalStrength) {
                level = signalStrength.level
                send()
            }

            private fun send() {
                trySend(if (isInService) Cellular.Signal(level) else Cellular.NoService)
            }
        }
    telephony.registerTelephonyCallback(context.mainExecutor, callback)
    awaitClose { telephony.unregisterTelephonyCallback(callback) }
}
