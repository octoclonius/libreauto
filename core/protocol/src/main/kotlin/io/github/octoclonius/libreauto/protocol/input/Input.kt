package io.github.octoclonius.libreauto.protocol.input

import io.github.octoclonius.libreauto.protocol.control.DEFAULT_DISPLAY_ID
import io.github.octoclonius.libreauto.protocol.control.ServiceDiscoveryResponse
import java.io.IOException

class InputSource(val channel: Int, val keycodes: List<Int>)

fun inputSource(response: ServiceDiscoveryResponse, displayId: Int): InputSource? {
    val service =
        response.services.firstOrNull {
            val source = it.input_source_service
            source != null && (source.display_id ?: DEFAULT_DISPLAY_ID) == displayId
        } ?: return null
    val channel = service.id ?: return null
    return InputSource(channel, service.input_source_service?.keycodes.orEmpty())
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
            event.meta_state ?: return null
            code.takeUnless { isPressed }
        }
