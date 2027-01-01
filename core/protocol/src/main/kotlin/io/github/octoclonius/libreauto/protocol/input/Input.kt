package io.github.octoclonius.libreauto.protocol.input

import io.github.octoclonius.libreauto.protocol.control.DEFAULT_DISPLAY_ID
import io.github.octoclonius.libreauto.protocol.control.ServiceDiscoveryResponse
import io.github.octoclonius.libreauto.protocol.control.channel
import java.io.IOException

class InputSource(val channel: Int, val keycodes: List<Int>)

fun inputSource(response: ServiceDiscoveryResponse, displayId: Int): InputSource? =
    response.services.firstNotNullOfOrNull { service ->
        service.input_source_service
            ?.takeIf { (it.display_id ?: DEFAULT_DISPLAY_ID) == displayId }
            ?.let { InputSource(service.channel, it.keycodes_supported) }
    }

fun keyBindingRequest(keycodes: List<Int>): ByteArray =
    KeyBindingRequest(keycodes = keycodes).encode()

@Throws(IOException::class)
fun parseKeyBindingResponse(body: ByteArray): Int? = KeyBindingResponse.ADAPTER.decode(body).status

@Throws(IOException::class)
fun parseInputReport(body: ByteArray): InputReport = InputReport.ADAPTER.decode(body)

fun releasedKeys(report: InputReport): List<Int>? =
    report.key_event
        .flatMap { it.keys }
        .mapNotNull { key ->
            val keycode = key.keycode ?: return null
            val isDown = key.down ?: return null
            keycode.takeUnless { isDown }
        }
