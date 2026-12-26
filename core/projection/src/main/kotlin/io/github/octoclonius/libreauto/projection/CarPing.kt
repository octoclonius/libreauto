package io.github.octoclonius.libreauto.projection

import android.os.SystemClock
import io.github.octoclonius.libreauto.projection.channel.ChannelSender
import io.github.octoclonius.libreauto.protocol.control.ControlMessageType
import io.github.octoclonius.libreauto.protocol.control.pingRequest
import java.io.IOException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

internal class CarPing(private val uptimeMillis: () -> Long) {

    companion object {
        const val PING_INTERVAL_MILLIS = 1_000L
        const val PING_TIMEOUT_MILLIS = 8_000L
    }

    private val lastHeardMillis = MutableStateFlow<Long?>(null)

    fun onHeard() {
        lastHeardMillis.value = uptimeMillis()
    }

    suspend fun awaitSilence(): Nothing {
        while (true) {
            val heardMillis = lastHeardMillis.filterNotNull().first()
            val silenceMillis = uptimeMillis() - heardMillis
            if (silenceMillis >= PING_TIMEOUT_MILLIS) {
                throw IOException("Heard nothing from the car for $silenceMillis ms")
            }
            delay(PING_TIMEOUT_MILLIS - silenceMillis)
        }
    }

    suspend fun sendPings(control: ChannelSender): Nothing {
        while (true) {
            delay(PING_INTERVAL_MILLIS)
            control.send(
                ControlMessageType.PING_REQUEST,
                pingRequest(SystemClock.uptimeNanos()),
            )
        }
    }
}
