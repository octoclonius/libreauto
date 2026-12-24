package io.github.octoclonius.libreauto.privileged.display

import android.companion.AssociationRequest
import android.companion.CompanionDeviceManager
import android.content.Context
import android.os.Process
import android.util.Log
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

internal class CompanionAssociation(private val context: Context) {

    companion object {
        private const val TAG = "CompanionAssociation"
        private const val PROFILE = AssociationRequest.DEVICE_PROFILE_APP_STREAMING
        private const val ROLE_GRANT_TIMEOUT_SECONDS = 15L
        private const val ADDRESS_OPTION = "--mac-address"
        private const val SELF_MANAGED = "true"
    }

    private val manager = context.getSystemService(CompanionDeviceManager::class.java)

    fun acquire(): Int {
        ours()?.let {
            Log.i(TAG, "Reusing the companion association $it")
            return it
        }
        val created = CountDownLatch(1)
        val listener = CompanionDeviceManager.OnAssociationsChangedListener {
            if (ours() != null) created.countDown()
        }
        manager.addOnAssociationsChangedListener(Runnable::run, listener)
        try {
            associate()
            created.await(ROLE_GRANT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        } finally {
            manager.removeOnAssociationsChangedListener(listener)
        }
        val id =
            checkNotNull(ours()) {
                "No companion association after $ROLE_GRANT_TIMEOUT_SECONDS s"
            }
        Log.i(TAG, "Created the companion association $id")
        return id
    }

    fun release(id: Int) {
        manager.disassociate(id)
        Log.i(TAG, "Removed the companion association $id")
    }

    private fun ours(): Int? =
        ourAssociationId(
            manager.myAssociations.map {
                AssociationEntry(it.id, it.deviceProfile, it.deviceMacAddress?.toString())
            },
            PROFILE,
        )

    private fun associate() {
        val withOptions =
            associate(
                ADDRESS_OPTION,
                ASSOCIATION_ADDRESS,
                "--profile",
                PROFILE,
                "--self-managed",
                SELF_MANAGED,
            )
        val result =
            if (withOptions.isOptionUnknown) {
                associate(ASSOCIATION_ADDRESS, PROFILE, SELF_MANAGED)
            } else {
                withOptions
            }
        check(result.exitValue == 0) {
            "${result.command} exited with ${result.exitValue}: ${result.output}"
        }
    }

    private fun associate(vararg arguments: String): CommandResult {
        val command =
            listOf(
                "cmd",
                "companiondevice",
                "associate",
                Process.myUserHandle().identifier.toString(),
                context.packageName,
                *arguments,
            )
        val process = ProcessBuilder(command).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
        return CommandResult(command.joinToString(" "), process.waitFor(), output)
    }

    private class CommandResult(val command: String, val exitValue: Int, val output: String) {
        val isOptionUnknown: Boolean
            get() = exitValue != 0 && ADDRESS_OPTION in output
    }
}
