package io.github.octoclonius.libreauto.projection.bluetooth

import io.github.octoclonius.libreauto.privileged.api.IHandsFreeProfileListener
import io.github.octoclonius.libreauto.privileged.api.IPhoneBluetoothService
import io.github.octoclonius.libreauto.projection.privileged.PrivilegedServiceConnection
import io.github.octoclonius.libreauto.projection.privileged.call
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow

internal class PrivilegedBluetooth(private val connection: PrivilegedServiceConnection) {

    val isHandsFreeProfileReady: Flow<Boolean> = channelFlow {
        val listener =
            object : IHandsFreeProfileListener.Stub() {
                override fun onHandsFreeProfileChanged(isReady: Boolean) {
                    trySend(isReady)
                }
            }
        connection.whileRunning("hands-free profile") { service ->
            val bluetooth =
                service.call("reach the phone's Bluetooth") { it.bluetoothService }
                    ?: return@whileRunning
            bluetooth.call("open the hands-free profile") {
                it.openHandsFreeProfile(listener)
            } ?: return@whileRunning
            try {
                awaitCancellation()
            } finally {
                trySend(false)
                bluetooth.call("close the hands-free profile") {
                    it.closeHandsFreeProfile(listener)
                }
            }
        }
    }

    fun turnOn(): Boolean = call("turn Bluetooth on") { it.turnOn() } == true

    fun address(): String? = call("read the phone's Bluetooth address") { it.address }

    fun pair(address: String): Boolean = call("pair with the car") { it.pair(address) } == true

    fun cancelPairing(address: String): Boolean =
        call("cancel the pairing with the car") { it.cancelPairing(address) } == true

    fun removePairing(address: String): Boolean =
        call("remove the pairing with the car") { it.removePairing(address) } == true

    fun setPin(address: String, pin: String): Boolean =
        call("set the car's PIN") { it.setPin(address, pin) } == true

    fun confirmPairing(address: String, isConfirmed: Boolean): Boolean =
        call("answer the pairing") { it.confirmPairing(address, isConfirmed) } == true

    fun allowHandsFree(address: String): Boolean =
        call("allow hands-free for the car") { it.allowHandsFree(address) } == true

    fun connectHandsFree(address: String): Boolean =
        call("connect hands-free to the car") { it.connectHandsFree(address) } == true

    private fun <T> call(action: String, block: (IPhoneBluetoothService) -> T): T? =
        connection.call("reach the phone's Bluetooth") { it.bluetoothService }?.call(action, block)
}
