package io.github.octoclonius.libreauto.privileged.display

import android.companion.AssociationRequest
import android.companion.CompanionDeviceManager
import android.content.Context
import android.os.Process
import android.os.SystemClock
import android.util.Log
import io.github.octoclonius.libreauto.privileged.userId
import java.util.concurrent.TimeUnit

internal class CompanionAssociation(private val context: Context) {

    companion object {
        private const val TAG = "CompanionAssociation"
        private const val PROFILE = AssociationRequest.DEVICE_PROFILE_APP_STREAMING
        private const val COMMAND_TIMEOUT_SECONDS = 5L
        private const val STORE_TIMEOUT_MILLIS = 5_000L
        private const val POLL_INTERVAL_MILLIS = 100L
        private const val ADDRESS_OPTION = "--mac-address"
        private const val SELF_MANAGED = "true"
    }

    private val manager = context.getSystemService(CompanionDeviceManager::class.java)

    fun acquire(): Int {
        ours()?.let {
            Log.i(TAG, "Reusing the companion association $it")
            return it
        }
        associate()
        val deadlineMillis = SystemClock.uptimeMillis() + STORE_TIMEOUT_MILLIS
        while (SystemClock.uptimeMillis() < deadlineMillis) {
            ours()?.let {
                Log.i(TAG, "Created the companion association $it")
                return it
            }
            SystemClock.sleep(POLL_INTERVAL_MILLIS)
        }
        error("No companion association after $STORE_TIMEOUT_MILLIS ms")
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
                Process.myUserHandle().userId.toString(),
                context.packageName,
                *arguments,
            )
        val process = ProcessBuilder(command).redirectErrorStream(true).start()
        if (!process.waitFor(COMMAND_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            process.destroyForcibly()
            error("${command.joinToString(" ")} didn't finish in ${COMMAND_TIMEOUT_SECONDS}s")
        }
        val output = process.inputStream.bufferedReader().use { it.readText() }.trim()
        return CommandResult(command.joinToString(" "), process.exitValue(), output)
    }

    private class CommandResult(val command: String, val exitValue: Int, val output: String) {
        val isOptionUnknown: Boolean
            get() = exitValue != 0 && ADDRESS_OPTION in output
    }
}
