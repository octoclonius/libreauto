package io.github.octoclonius.libreauto.projection.bluetooth

import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.util.Log
import io.github.octoclonius.libreauto.projection.channel.CarChannel
import io.github.octoclonius.libreauto.projection.channel.ChannelSender
import io.github.octoclonius.libreauto.projection.permissions.PermissionsRepository
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.protocol.ChannelMessage
import io.github.octoclonius.libreauto.protocol.bluetooth.BluetoothMessageType
import io.github.octoclonius.libreauto.protocol.bluetooth.CarBluetooth
import io.github.octoclonius.libreauto.protocol.bluetooth.authenticationResult
import io.github.octoclonius.libreauto.protocol.bluetooth.isAuthenticationResultSent
import io.github.octoclonius.libreauto.protocol.bluetooth.pairingRequest
import io.github.octoclonius.libreauto.protocol.bluetooth.parseAuthenticationData
import io.github.octoclonius.libreauto.protocol.bluetooth.parsePairingResponse
import io.github.octoclonius.libreauto.protocol.control.ProtocolVersion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

internal class BluetoothChannel(
    private val context: Context,
    sender: ChannelSender,
    private val car: CarBluetooth,
    private val version: ProtocolVersion,
    private val privileged: PrivilegedServiceConnection,
    private val permissions: PermissionsRepository,
    private val scope: CoroutineScope,
) : CarChannel(sender, "Bluetooth") {

    companion object {
        private const val TAG = "BluetoothChannel"
    }

    private var handsFree: CarHandsFree? = null

    override fun onOpened() {
        val address = car.carAddress.uppercase()
        if (!BluetoothAdapter.checkBluetoothAddress(address)) {
            Log.w(TAG, "The car's Bluetooth address \"${car.carAddress}\" isn't one")
            return
        }
        scope.launch {
            if (!permissions.state.value.isNearbyDevicesAllowed) {
                Log.i(TAG, "Hands-free waits until LibreAuto may connect to nearby devices")
            }
            permissions.state.first { it.isNearbyDevicesAllowed }
            connectHandsFree(address)
        }
    }

    override fun handle(message: ChannelMessage): Boolean {
        when (message.type) {
            BluetoothMessageType.PAIRING_RESPONSE ->
                handsFree?.onPairingResponse(parsePairingResponse(message.body))
            BluetoothMessageType.AUTHENTICATION_DATA ->
                handsFree?.onAuthenticationData(parseAuthenticationData(message.body))
            else -> return false
        }
        return true
    }

    private suspend fun connectHandsFree(address: String) {
        val connecting =
            CarHandsFree(
                context,
                PrivilegedBluetooth(privileged),
                scope,
                address,
                car.pairingMethod,
                { phoneAddress, method ->
                    sender.send(
                        BluetoothMessageType.PAIRING_REQUEST,
                        pairingRequest(phoneAddress, method),
                    )
                },
                ::sendAuthenticationResult,
            )
        handsFree = connecting
        connecting.run()
    }

    private fun sendAuthenticationResult(status: Int) {
        if (!isAuthenticationResultSent(version)) {
            Log.i(TAG, "Not sending the authentication result to a car on protocol $version")
            return
        }
        sender.send(BluetoothMessageType.AUTHENTICATION_RESULT, authenticationResult(status))
    }
}
