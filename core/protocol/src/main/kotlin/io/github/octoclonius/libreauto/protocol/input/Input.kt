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
            ?.let { InputSource(service.channel, it.keycodes) }
    }

fun inputBindingRequest(keycodes: List<Int>): ByteArray =
    InputBindingRequest(keycodes = keycodes).encode()

@Throws(IOException::class)
fun parseInputBindingResponse(body: ByteArray): Int? =
    InputBindingResponse.ADAPTER.decode(body).status

@Throws(IOException::class)
fun parseInputReport(body: ByteArray): InputReport = InputReport.ADAPTER.decode(body)

fun releasedButtons(report: InputReport): List<Int>? =
    report.buttons
        .flatMap { it.events }
        .mapNotNull { event ->
            val code = event.code ?: return null
            val isPressed = event.pressed ?: return null
            code.takeUnless { isPressed }
        }
