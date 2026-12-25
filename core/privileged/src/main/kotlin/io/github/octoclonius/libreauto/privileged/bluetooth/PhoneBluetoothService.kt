package io.github.octoclonius.libreauto.privileged.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Parcel
import io.github.octoclonius.libreauto.privileged.api.IPhoneBluetoothService
import io.github.octoclonius.libreauto.privileged.checkAppCaller
import io.github.octoclonius.libreauto.privileged.identityCall
import io.github.octoclonius.libreauto.privileged.settings.PhoneSettings

@SuppressLint("HardwareIds")
internal class PhoneBluetoothService(
    context: Context,
    private val settings: PhoneSettings,
    private val appUid: Int,
) : IPhoneBluetoothService.Stub() {

    companion object {
        private const val TAG = "PhoneBluetoothService"
    }

    private val adapter = context.getSystemService(BluetoothManager::class.java).adapter
    private val handsFree = HandsFreeProfile(context, adapter)

    override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        checkAppCaller(TAG, code, appUid)
        return super.onTransact(code, data, reply, flags)
    }

    override fun turnOn(): Boolean =
        identityCall(TAG, "Turning Bluetooth on") { settings.turnOnBluetooth() } == true

    override fun getAddress(): String? =
        identityCall(TAG, "Reading the phone's Bluetooth address") { adapter.address }

    override fun pair(address: String): Boolean =
        deviceCall("Pairing with", address) {
            if (adapter.isDiscovering) adapter.cancelDiscovery()
            createBond()
        }

    override fun cancelPairing(address: String): Boolean =
        deviceCall("Canceling the pairing with", address) { cancelBondProcess() }

    override fun removePairing(address: String): Boolean =
        deviceCall("Removing the pairing with", address) { removeBond() }

    override fun setPin(address: String, pin: String): Boolean =
        deviceCall("Setting the PIN for", address) { setPin(pin) }

    override fun confirmPairing(address: String, isConfirmed: Boolean): Boolean =
        deviceCall("Answering the pairing with", address) {
            setPairingConfirmation(isConfirmed)
        }

    override fun allowHandsFree(address: String): Boolean =
        deviceCall("Allowing hands-free for", address) {
            handsFree.headset()?.allow(this) == true
        }

    override fun connectHandsFree(address: String): Boolean =
        deviceCall("Connecting hands-free to", address) {
            val headset = handsFree.headset() ?: return@deviceCall false
            headset.allow(this) && headset.connect(this)
        }

    private fun BluetoothHeadset.allow(device: BluetoothDevice): Boolean =
        setConnectionPolicy(device, BluetoothProfile.CONNECTION_POLICY_ALLOWED)

    private fun deviceCall(
        action: String,
        address: String,
        call: BluetoothDevice.() -> Boolean,
    ): Boolean =
        identityCall(TAG, "$action $address") { adapter.getRemoteDevice(address).call() } == true
}
